package com.dedsec.lab.feature.profiler

import com.google.i18n.phonenumbers.PhoneNumberToCarrierMapper
import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.Phonenumber
import com.google.i18n.phonenumbers.geocoding.PhoneNumberOfflineGeocoder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhoneIntelService @Inject constructor() {
    private val util = PhoneNumberUtil.getInstance()
    private val carrier = PhoneNumberToCarrierMapper.getInstance()
    private val geocoder = PhoneNumberOfflineGeocoder.getInstance()

    fun inspect(raw: String): PhoneIntel {
        return runCatching {
            val number = util.parse(raw, "ZZ")
            val valid = util.isValidNumber(number)
            PhoneIntel(
                raw = raw,
                e164 = util.format(number, PhoneNumberUtil.PhoneNumberFormat.E164),
                valid = valid,
                region = util.getRegionCodeForNumber(number) ?: "UNKNOWN",
                carrier = carrier.getNameForNumber(number, Locale.ENGLISH).ifBlank { "UNKNOWN" },
                lineType = lineType(number),
                detail = "${geocoder.getDescriptionForNumber(number, Locale.ENGLISH)} | national ${util.format(number, PhoneNumberUtil.PhoneNumberFormat.NATIONAL)}"
            )
        }.getOrElse {
            PhoneIntel(raw, detail = "libphonenumber could not parse this number: ${it.message}")
        }
    }

    private fun lineType(number: Phonenumber.PhoneNumber): String =
        when (util.getNumberType(number)) {
            PhoneNumberUtil.PhoneNumberType.MOBILE -> "MOBILE"
            PhoneNumberUtil.PhoneNumberType.FIXED_LINE -> "FIXED LINE"
            PhoneNumberUtil.PhoneNumberType.FIXED_LINE_OR_MOBILE -> "FIXED / MOBILE"
            PhoneNumberUtil.PhoneNumberType.TOLL_FREE -> "TOLL FREE"
            PhoneNumberUtil.PhoneNumberType.VOIP -> "VOIP"
            PhoneNumberUtil.PhoneNumberType.PREMIUM_RATE -> "PREMIUM RATE"
            PhoneNumberUtil.PhoneNumberType.SHARED_COST -> "SHARED COST"
            PhoneNumberUtil.PhoneNumberType.PERSONAL_NUMBER -> "PERSONAL"
            PhoneNumberUtil.PhoneNumberType.PAGER -> "PAGER"
            PhoneNumberUtil.PhoneNumberType.UAN -> "UAN"
            PhoneNumberUtil.PhoneNumberType.VOICEMAIL -> "VOICEMAIL"
            else -> "UNKNOWN"
        }
}
