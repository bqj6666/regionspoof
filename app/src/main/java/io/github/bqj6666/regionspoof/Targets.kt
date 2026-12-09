package io.github.bqj6666.regionspoof

/** 目标包 → 期望国家（ISO-3166 alpha-2，小写用于 telephony） */
object Targets {
    const val REGION = "TW"
    val packages = setOf(
        "com.google.android.wearable.app",
        "com.google.android.apps.healthdata",
        "com.fitbit.FitbitMobile"
    )
}
