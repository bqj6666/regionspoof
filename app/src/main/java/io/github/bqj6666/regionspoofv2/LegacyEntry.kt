package io.github.bqj6666.regionspoofv2

import android.util.Log
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

/**
 * 经典 Xposed API 入口（LSPosed 全版本都支持）：
 * 只对 scope.list 里的包生效，替换地区/语言/时区/运营商读取结果。
 */
class LegacyEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        val pkg = lpparam.packageName
        if (pkg !in Targets.packages) return
        Log.i("RegionSpoof", "legacy injected into $pkg")

        runCatching {
            XposedHelpers.findAndHookMethod("java.util.Locale", lpparam.classLoader, "getDefault",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        param.result = java.util.Locale.forLanguageTag(Targets.LOCALE)
                    }
                })
        }
        runCatching {
            XposedHelpers.findAndHookMethod("java.util.TimeZone", lpparam.classLoader, "getDefault",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        param.result = java.util.TimeZone.getTimeZone(Targets.TIMEZONE)
                    }
                })
        }
        runCatching {
            listOf("getSimCountryIso", "getNetworkCountryIso").forEach { m ->
                XposedHelpers.findAndHookMethod("android.telephony.TelephonyManager",
                    lpparam.classLoader, m, object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            param.result = Targets.REGION.lowercase()
                        }
                    })
            }
        }
        runCatching {
            XposedHelpers.findAndHookMethod("android.telephony.TelephonyManager",
                lpparam.classLoader, "getLine1Number",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        param.result = Targets.PHONE_NUMBER
                    }
                })
        }
        runCatching {
            listOf("getSimOperator", "getNetworkOperator").forEach { m ->
                XposedHelpers.findAndHookMethod("android.telephony.TelephonyManager",
                    lpparam.classLoader, m, object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            param.result = Targets.MCC_MNC
                        }
                    })
            }
            XposedHelpers.findAndHookMethod("android.telephony.TelephonyManager",
                lpparam.classLoader, "getSimOperatorName", object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        param.result = Targets.CARRIER_NAME
                    }
                })
        }
        runCatching {
            XposedHelpers.findAndHookMethod("android.telephony.SubscriptionInfo",
                lpparam.classLoader, "getCountryIso", object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        param.result = Targets.REGION.lowercase()
                    }
                })
        }
        runCatching {
            XposedHelpers.findAndHookMethod("android.provider.Settings\$Global",
                lpparam.classLoader, "getString",
                android.content.ContentResolver::class.java, String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (param.args.getOrNull(1) == "wear_companion_locale_country") {
                            param.result = Targets.REGION
                        }
                    }
                })
        }
    }
}
