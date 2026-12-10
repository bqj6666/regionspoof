package io.github.bqj6666.regionspoofv5

/** 目标包 → 期望国家（ISO-3166 alpha-2，小写用于 telephony） */
object Targets {
    const val REGION = "TW"
    const val LOCALE = "zh-TW"
    const val TIMEZONE = "Asia/Taipei"
    const val MCC_MNC = "46601"
    const val CARRIER_NAME = "TW Mobile"
    const val PHONE_NUMBER = "+886900000000"   // 台湾地区的中文，不是 "tw"(Twi)
    val packages = setOf(
        "com.fitbit.FitbitMobile",
        "com.google.android.apps.wear.companion",
        "com.google.android.apps.healthdata"
    )
}
