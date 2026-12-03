package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R

data class SchoolVisualPreset(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val logoUri: String,
    val bannerUri: String,
    @DrawableRes val logoResId: Int,
    @DrawableRes val bannerResId: Int
)

object SchoolVisualResources {
    const val RES_PREFIX = "res://drawable/"

    const val URI_MIRAJ_HUB_LOGO = "res://drawable/img_miraj_hub_logo"

    const val URI_MOGOLBASA_BANNER = "res://drawable/img_campus_banner"
    const val URI_MOGOLBASA_LOGO = "res://drawable/img_school_icon_fg"

    const val URI_PROGOTI_BANNER = "res://drawable/img_progoti_banner"
    const val URI_PROGOTI_LOGO = "res://drawable/img_progoti_logo"

    const val URI_MEDHA_BIKASH_BANNER = "res://drawable/img_medha_bikash_banner"
    const val URI_MEDHA_BIKASH_LOGO = "res://drawable/img_medha_bikash_logo"

    val presets: List<SchoolVisualPreset> = listOf(
        SchoolVisualPreset(
            id = "classic",
            titleBn = "মোগলবাসা কিন্ডার গার্টেন",
            titleEn = "Mogolbasa KG Emblem",
            logoUri = URI_MOGOLBASA_LOGO,
            bannerUri = URI_MOGOLBASA_BANNER,
            logoResId = R.drawable.img_mogolbasa_official_logo,
            bannerResId = R.drawable.img_mogolbasa_official_banner
        ),
        SchoolVisualPreset(
            id = "progoti",
            titleBn = "প্রগতি মডেল স্কুল",
            titleEn = "Progoti Model Emblem",
            logoUri = URI_PROGOTI_LOGO,
            bannerUri = URI_PROGOTI_BANNER,
            logoResId = R.drawable.img_progoti_official_logo,
            bannerResId = R.drawable.img_progoti_official_banner
        ),
        SchoolVisualPreset(
            id = "medha_bikash",
            titleBn = "মেধা বিকাশ মডেল স্কুল",
            titleEn = "Medha Bikash Emblem",
            logoUri = URI_MEDHA_BIKASH_LOGO,
            bannerUri = URI_MEDHA_BIKASH_BANNER,
            logoResId = R.drawable.img_medha_bikash_official_logo,
            bannerResId = R.drawable.img_medha_bikash_official_banner
        )
    )

    @DrawableRes
    fun resolveDrawableResId(uriString: String?): Int? {
        val raw = uriString?.trim().orEmpty()
        if (!raw.startsWith(RES_PREFIX, ignoreCase = true)) return null
        val key = raw.substring(RES_PREFIX.length).trim().lowercase()
        return when (key) {
            "img_miraj_hub_logo" -> R.drawable.img_miraj_hub_logo
            "img_campus_banner", "img_mogolbasa_banner", "img_mogolbasa_official_banner" ->
                R.drawable.img_mogolbasa_official_banner
            "img_school_icon_fg", "img_mogolbasa_logo", "img_mogolbasa_official_logo" ->
                R.drawable.img_mogolbasa_official_logo
            "img_progoti_banner", "img_progoti_official_banner" ->
                R.drawable.img_progoti_official_banner
            "img_progoti_logo", "img_progoti_official_logo" ->
                R.drawable.img_progoti_official_logo
            "img_medha_bikash_banner", "img_medha_bikash_official_banner" ->
                R.drawable.img_medha_bikash_official_banner
            "img_medha_bikash_logo", "img_medha_bikash_official_logo" ->
                R.drawable.img_medha_bikash_official_logo
            else -> null
        }
    }

    fun defaultBannerUriForSchool(schoolId: String?, codePrefix: String? = null): String {
        val id = schoolId?.trim().orEmpty()
        val prefix = codePrefix?.trim()?.uppercase().orEmpty()
        return when {
            id == "sch_progoti" || prefix == "PMS" -> URI_PROGOTI_BANNER
            id == "sch_medha_bikash" || prefix == "MBMS" -> URI_MEDHA_BIKASH_BANNER
            else -> URI_MOGOLBASA_BANNER
        }
    }

    fun defaultLogoUriForSchool(schoolId: String?, codePrefix: String? = null): String {
        val id = schoolId?.trim().orEmpty()
        val prefix = codePrefix?.trim()?.uppercase().orEmpty()
        return when {
            id == "sch_progoti" || prefix == "PMS" -> URI_PROGOTI_LOGO
            id == "sch_medha_bikash" || prefix == "MBMS" -> URI_MEDHA_BIKASH_LOGO
            else -> URI_MOGOLBASA_LOGO
        }
    }

    @DrawableRes
    fun defaultBannerResForSchool(schoolId: String?, codePrefix: String? = null): Int {
        val id = schoolId?.trim().orEmpty()
        val prefix = codePrefix?.trim()?.uppercase().orEmpty()
        return when {
            id == "sch_progoti" || prefix == "PMS" -> R.drawable.img_progoti_official_banner
            id == "sch_medha_bikash" || prefix == "MBMS" -> R.drawable.img_medha_bikash_official_banner
            else -> R.drawable.img_mogolbasa_official_banner
        }
    }

    @DrawableRes
    fun defaultLogoResForSchool(schoolId: String?, codePrefix: String? = null): Int {
        val id = schoolId?.trim().orEmpty()
        val prefix = codePrefix?.trim()?.uppercase().orEmpty()
        return when {
            id == "sch_progoti" || prefix == "PMS" -> R.drawable.img_progoti_official_logo
            id == "sch_medha_bikash" || prefix == "MBMS" -> R.drawable.img_medha_bikash_official_logo
            else -> R.drawable.img_mogolbasa_official_logo
        }
    }

    fun loadBitmapFromUriOrResource(
        context: Context,
        uriString: String?,
        schoolId: String? = null,
        codePrefix: String? = null
    ): Bitmap? {
        val bundledRes = resolveDrawableResId(uriString)
        if (bundledRes != null) {
            return runCatching {
                BitmapFactory.decodeResource(context.resources, bundledRes)
            }.getOrNull()
        }
        if (!uriString.isNullOrBlank()) {
            val decoded = runCatching {
                val parsed = Uri.parse(uriString)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, parsed)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                    }
                } else {
                    context.contentResolver.openInputStream(parsed)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }
        return runCatching {
            BitmapFactory.decodeResource(
                context.resources,
                defaultLogoResForSchool(schoolId, codePrefix)
            )
        }.getOrNull()
    }
}

@Composable
fun SchoolLogoImage(
    logoUri: String?,
    schoolId: String? = null,
    codePrefix: String? = null,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bundledResId = SchoolVisualResources.resolveDrawableResId(logoUri)
    when {
        bundledResId != null -> {
            Image(
                painter = painterResource(id = bundledResId),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        !logoUri.isNullOrBlank() -> {
            AsyncImage(
                model = logoUri,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        else -> {
            Image(
                painter = painterResource(
                    id = SchoolVisualResources.defaultLogoResForSchool(schoolId, codePrefix)
                ),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    }
}

@Composable
fun SchoolBannerImage(
    bannerUri: String?,
    schoolId: String? = null,
    codePrefix: String? = null,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bundledResId = SchoolVisualResources.resolveDrawableResId(bannerUri)
    when {
        bundledResId != null -> {
            Image(
                painter = painterResource(id = bundledResId),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        !bannerUri.isNullOrBlank() -> {
            AsyncImage(
                model = bannerUri,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        else -> {
            Image(
                painter = painterResource(
                    id = SchoolVisualResources.defaultBannerResForSchool(schoolId, codePrefix)
                ),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    }
}
