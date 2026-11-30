package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.ContactInfo
import com.example.model.HeroBannerInfo
import com.example.model.PrincipalInfo
import com.example.model.SchoolProfileConfig
import com.example.model.SchoolStats
import com.example.model.SmsGatewayConfig
import org.json.JSONObject

data class SchoolWhiteLabelSnapshot(
    val schoolConfig: SchoolProfileConfig,
    val heroInfo: HeroBannerInfo,
    val stats: SchoolStats,
    val principalInfo: PrincipalInfo,
    val contactInfo: ContactInfo,
    val smsGatewayConfig: SmsGatewayConfig
)

class SchoolConfigStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun saveSnapshot(snapshot: SchoolWhiteLabelSnapshot) {
        val json = JSONObject().apply {
            put("schoolShortNameBn", snapshot.schoolConfig.schoolShortNameBn)
            put("schoolShortNameEn", snapshot.schoolConfig.schoolShortNameEn)
            put("schoolFullNameBn", snapshot.schoolConfig.schoolFullNameBn)
            put("schoolFullNameEn", snapshot.schoolConfig.schoolFullNameEn)
            put("schoolCodePrefix", snapshot.schoolConfig.schoolCodePrefix)
            put("locationShortBn", snapshot.schoolConfig.locationShortBn)
            put("locationShortEn", snapshot.schoolConfig.locationShortEn)
            put("eiinNumber", snapshot.schoolConfig.eiinNumber)
            put("establishedYear", snapshot.schoolConfig.establishedYear)
            put("bkashNumber", snapshot.schoolConfig.bkashNumber)
            put("nagadNumber", snapshot.schoolConfig.nagadNumber)
            put("rocketNumber", snapshot.schoolConfig.rocketNumber)
            put("customLogoUri", snapshot.schoolConfig.customLogoUri ?: "")

            put("heroBadgeBn", snapshot.heroInfo.statusBadgeBn)
            put("heroBadgeEn", snapshot.heroInfo.statusBadgeEn)
            put("heroTitleBn", snapshot.heroInfo.titleBn)
            put("heroTitleEn", snapshot.heroInfo.titleEn)
            put("heroTaglineBn", snapshot.heroInfo.taglineBn)
            put("heroTaglineEn", snapshot.heroInfo.taglineEn)
            put("heroCustomBannerUri", snapshot.heroInfo.customBannerUri?.toString() ?: "")

            put("statStudents", snapshot.stats.students)
            put("statTeachers", snapshot.stats.teachers)
            put("statPassRate", snapshot.stats.passRate)
            put("statCampusAreaBn", snapshot.stats.campusAreaBn)
            put("statCampusAreaEn", snapshot.stats.campusAreaEn)

            put("principalNameBn", snapshot.principalInfo.nameBn)
            put("principalNameEn", snapshot.principalInfo.nameEn)
            put("principalDesignationBn", snapshot.principalInfo.designationBn)
            put("principalDesignationEn", snapshot.principalInfo.designationEn)
            put("principalQuoteBn", snapshot.principalInfo.quoteBn)
            put("principalQuoteEn", snapshot.principalInfo.quoteEn)
            put("principalFullMsgBn", snapshot.principalInfo.fullMessageBn)
            put("principalFullMsgEn", snapshot.principalInfo.fullMessageEn)
            put("principalCustomPhotoUri", snapshot.principalInfo.customPhotoUri?.toString() ?: "")

            put("addressBn", snapshot.contactInfo.addressBn)
            put("addressEn", snapshot.contactInfo.addressEn)
            put("officePhone", snapshot.contactInfo.officePhone)
            put("hotline", snapshot.contactInfo.hotline)
            put("emergencyHelpline", snapshot.contactInfo.emergencyHelpline)
            put("email", snapshot.contactInfo.email)
            put("hoursBn", snapshot.contactInfo.hoursBn)
            put("hoursEn", snapshot.contactInfo.hoursEn)

            put("smsWebhookUrl", snapshot.smsGatewayConfig.webhookUrl)
            put("smsApiKey", snapshot.smsGatewayConfig.apiKey)
            put("smsSenderId", snapshot.smsGatewayConfig.senderId)
            put("smsAbsentBn", snapshot.smsGatewayConfig.templateAbsentBn)
            put("smsAbsentEn", snapshot.smsGatewayConfig.templateAbsentEn)
            put("smsPresentBn", snapshot.smsGatewayConfig.templatePresentBn)
            put("smsPresentEn", snapshot.smsGatewayConfig.templatePresentEn)
        }
        prefs.edit().putString(KEY_SNAPSHOT_JSON, json.toString()).apply()
    }

    fun loadSnapshot(): SchoolWhiteLabelSnapshot? {
        val raw = prefs.getString(KEY_SNAPSHOT_JSON, null)?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val defCfg = SchoolProfileConfig()
            val defHero = HeroBannerInfo()
            val defStats = SchoolStats()
            val defPrin = PrincipalInfo()
            val defContact = ContactInfo()
            val defSms = SmsGatewayConfig()

            val logoStr = obj.optString("customLogoUri", "").trim().takeIf { it.isNotEmpty() }
            val bannerUri = obj.optString("heroCustomBannerUri", "").trim().takeIf { it.isNotEmpty() }?.let { Uri.parse(it) }
            val prinPhotoUri = obj.optString("principalCustomPhotoUri", "").trim().takeIf { it.isNotEmpty() }?.let { Uri.parse(it) }

            SchoolWhiteLabelSnapshot(
                schoolConfig = SchoolProfileConfig(
                    schoolShortNameBn = obj.optString("schoolShortNameBn", defCfg.schoolShortNameBn).ifBlank { defCfg.schoolShortNameBn },
                    schoolShortNameEn = obj.optString("schoolShortNameEn", defCfg.schoolShortNameEn).ifBlank { defCfg.schoolShortNameEn },
                    schoolFullNameBn = obj.optString("schoolFullNameBn", defCfg.schoolFullNameBn).ifBlank { defCfg.schoolFullNameBn },
                    schoolFullNameEn = obj.optString("schoolFullNameEn", defCfg.schoolFullNameEn).ifBlank { defCfg.schoolFullNameEn },
                    schoolCodePrefix = obj.optString("schoolCodePrefix", defCfg.schoolCodePrefix).ifBlank { defCfg.schoolCodePrefix },
                    locationShortBn = obj.optString("locationShortBn", defCfg.locationShortBn).ifBlank { defCfg.locationShortBn },
                    locationShortEn = obj.optString("locationShortEn", defCfg.locationShortEn).ifBlank { defCfg.locationShortEn },
                    eiinNumber = obj.optString("eiinNumber", defCfg.eiinNumber).ifBlank { defCfg.eiinNumber },
                    establishedYear = obj.optString("establishedYear", defCfg.establishedYear).ifBlank { defCfg.establishedYear },
                    bkashNumber = obj.optString("bkashNumber", defCfg.bkashNumber).ifBlank { defCfg.bkashNumber },
                    nagadNumber = obj.optString("nagadNumber", defCfg.nagadNumber).ifBlank { defCfg.nagadNumber },
                    rocketNumber = obj.optString("rocketNumber", defCfg.rocketNumber).ifBlank { defCfg.rocketNumber },
                    customLogoUri = logoStr
                ),
                heroInfo = HeroBannerInfo(
                    statusBadgeBn = obj.optString("heroBadgeBn", defHero.statusBadgeBn),
                    statusBadgeEn = obj.optString("heroBadgeEn", defHero.statusBadgeEn),
                    titleBn = obj.optString("heroTitleBn", defHero.titleBn),
                    titleEn = obj.optString("heroTitleEn", defHero.titleEn),
                    taglineBn = obj.optString("heroTaglineBn", defHero.taglineBn),
                    taglineEn = obj.optString("heroTaglineEn", defHero.taglineEn),
                    customBannerUri = bannerUri
                ),
                stats = SchoolStats(
                    students = obj.optString("statStudents", defStats.students),
                    teachers = obj.optString("statTeachers", defStats.teachers),
                    passRate = obj.optString("statPassRate", defStats.passRate),
                    campusAreaBn = obj.optString("statCampusAreaBn", defStats.campusAreaBn),
                    campusAreaEn = obj.optString("statCampusAreaEn", defStats.campusAreaEn)
                ),
                principalInfo = PrincipalInfo(
                    nameBn = obj.optString("principalNameBn", defPrin.nameBn),
                    nameEn = obj.optString("principalNameEn", defPrin.nameEn),
                    designationBn = obj.optString("principalDesignationBn", defPrin.designationBn),
                    designationEn = obj.optString("principalDesignationEn", defPrin.designationEn),
                    quoteBn = obj.optString("principalQuoteBn", defPrin.quoteBn),
                    quoteEn = obj.optString("principalQuoteEn", defPrin.quoteEn),
                    fullMessageBn = obj.optString("principalFullMsgBn", defPrin.fullMessageBn),
                    fullMessageEn = obj.optString("principalFullMsgEn", defPrin.fullMessageEn),
                    customPhotoUri = prinPhotoUri
                ),
                contactInfo = ContactInfo(
                    addressBn = obj.optString("addressBn", defContact.addressBn),
                    addressEn = obj.optString("addressEn", defContact.addressEn),
                    officePhone = obj.optString("officePhone", defContact.officePhone),
                    hotline = obj.optString("hotline", defContact.hotline),
                    emergencyHelpline = obj.optString("emergencyHelpline", defContact.emergencyHelpline),
                    email = obj.optString("email", defContact.email),
                    hoursBn = obj.optString("hoursBn", defContact.hoursBn),
                    hoursEn = obj.optString("hoursEn", defContact.hoursEn)
                ),
                smsGatewayConfig = SmsGatewayConfig(
                    webhookUrl = obj.optString("smsWebhookUrl", defSms.webhookUrl),
                    apiKey = obj.optString("smsApiKey", defSms.apiKey),
                    senderId = obj.optString("smsSenderId", defSms.senderId),
                    templateAbsentBn = obj.optString("smsAbsentBn", defSms.templateAbsentBn),
                    templateAbsentEn = obj.optString("smsAbsentEn", defSms.templateAbsentEn),
                    templatePresentBn = obj.optString("smsPresentBn", defSms.templatePresentBn),
                    templatePresentEn = obj.optString("smsPresentEn", defSms.templatePresentEn)
                )
            )
        }.getOrNull()
    }

    companion object {
        private const val PREFS_NAME = "school_white_label_prefs"
        private const val KEY_SNAPSHOT_JSON = "school_white_label_snapshot_v1"
    }
}
