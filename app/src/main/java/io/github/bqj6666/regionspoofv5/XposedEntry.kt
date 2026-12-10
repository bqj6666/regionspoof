package io.github.bqj6666.regionspoofv5

import android.content.res.Resources
import android.telephony.TelephonyManager
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.HotReloadedParam
import io.github.libxposed.api.XposedModuleInterface.HotReloadingParam
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

/**
 * 极简地区伪装：仅对 scope.list 里的包生效，任何 hook 失败都静默跳过。
 * 三个读取点：
 *  1) Settings.Global.getString(cr, "wear_companion_locale_country")
 *  2) Configuration 的 locale
 *  3) TelephonyManager 的 SIM/网络国家
 */
class XposedEntry : XposedModule() {

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        
    }

    override fun onHotReloading(param: HotReloadingParam): Boolean = true

    override fun onHotReloaded(param: HotReloadedParam) {}

    override fun onPackageReady(param: PackageReadyParam) {
        val pkg = param.packageName
        runCatching {
            val d = java.io.File("/sdcard/Android/data/$pkg/files")
            d.mkdirs()
            java.io.File(d, "regionspoof_injected.txt")
                .writeText("injected $pkg ${Targets.REGION}/${Targets.LOCALE} ${System.currentTimeMillis()}\n")
        }
        if (pkg !in Targets.packages) return
        
        runCatching { hookWearCountry(pkg) }
        runCatching { hookLocale(pkg) }
        runCatching { hookTimeZone(pkg) }
        runCatching { hookSimIdentity(pkg) }
        runCatching { hookCellAndLocation(pkg) }
        runCatching { hookTelephony(pkg) }
        runCatching { hookTelephonyDeep(pkg) }
        runCatching { hookWifi(pkg) }
        runCatching { hookWeb(pkg) }
    }

    /** 让 Wear 伴侣读到期望国家而不是 CN */
    private fun hookWearCountry(pkg: String) {
        val cls = Class.forName("android.provider.Settings\$Global")
        val getString = cls.getMethod(
            "getString", android.content.ContentResolver::class.java, String::class.java
        )
        hook(getString).intercept { chain ->
            val key = chain.args.getOrNull(1) as? String
            if (key == "wear_companion_locale_country") Targets.REGION else chain.proceed()
        }
    }

    /** 让目标应用看到 zh-TW，从而把国家算成 TW */
    private fun hookLocale(pkg: String) {
        val target = java.util.Locale.forLanguageTag(Targets.LOCALE)
        val getDefault = java.util.Locale::class.java.getMethod("getDefault")
        hook(getDefault).intercept { target }
        val cfgLocales = Class.forName("android.content.res.Configuration")
            .getMethod("getLocales")
        hook(cfgLocales).intercept { android.os.LocaleList(target) }
        runCatching {
            val listDefault = Class.forName("android.os.LocaleList").getMethod("getDefault")
            hook(listDefault).intercept { android.os.LocaleList(target) }
        }
    }

    /** 更深一层的运营商信息：SubscriptionInfo.iso、MCC/MNC、运营商名 */
    private fun hookTelephonyDeep(pkg: String) {
        runCatching {
            val subInfo = Class.forName("android.telephony.SubscriptionInfo")
            hook(subInfo.getMethod("getCountryIso")).intercept { Targets.REGION.lowercase() }
        }
        runCatching {
            val tm = Class.forName("android.telephony.TelephonyManager")
            listOf("getSimOperator", "getNetworkOperator").forEach { name ->
                hook(tm.getMethod(name)).intercept { "46601" }   // 台湾 MCC 466
            }
            hook(tm.getMethod("getSimOperatorName")).intercept { "TW Mobile" }
        }
    }

    /** 基站 MCC/MNC 与位置：让应用看到台湾基站与台北坐标 */
    private fun hookCellAndLocation(pkg: String) {
        runCatching {
            val ci = Class.forName("android.telephony.CellIdentity")
            hook(ci.getMethod("getMccString")).intercept { "466" }
            runCatching { hook(ci.getMethod("getMncString")).intercept { "01" } }
        }
        runCatching {
            val ss = Class.forName("android.telephony.ServiceState")
            hook(ss.getMethod("getOperatorNumeric")).intercept { Targets.MCC_MNC }
        }
        runCatching {
            val lm = Class.forName("android.location.LocationManager")
            val fake = android.location.Location("").apply {
                latitude = 25.0330; longitude = 121.5654      // 台北
                accuracy = 10f
                time = System.currentTimeMillis()
            }
            hook(lm.getMethod("getLastKnownLocation", String::class.java)).intercept { fake }
        }
    }

    /** SIM 身份：号码、MCC/MNC、运营商名、订阅国家 */
    private fun hookSimIdentity(pkg: String) {
        val tm = Class.forName("android.telephony.TelephonyManager")
        hook(tm.getMethod("getLine1Number")).intercept { Targets.PHONE_NUMBER }
        hook(tm.getMethod("getSimOperator")).intercept { Targets.MCC_MNC }
        hook(tm.getMethod("getNetworkOperator")).intercept { Targets.MCC_MNC }
        hook(tm.getMethod("getSimOperatorName")).intercept { Targets.CARRIER_NAME }
        val sub = Class.forName("android.telephony.SubscriptionInfo")
        hook(sub.getMethod("getCountryIso")).intercept { Targets.REGION.lowercase() }
    }

    /** 记录 WebView 打开的 URL，用于定位服务端判定的网页地址 */
    private fun hookWeb(pkg: String) {
        runCatching {
            val wv = Class.forName("android.webkit.WebView")
            val m = wv.getMethod("loadUrl", String::class.java)
            hook(m).intercept { chain ->
                runCatching {
                    val url = chain.args.getOrNull(0) as? String ?: ""
                    val d = java.io.File("/sdcard/Android/data/$pkg/files")
                    d.mkdirs()
                    java.io.File(d, "regionspoof_urls.txt").appendText("$url\n")
                }
                chain.proceed()
            }
        }
    }

    /** Wi-Fi 信息：SSID/BSSID 伪装为台湾常见网络 */
    private fun hookWifi(pkg: String) {
        runCatching {
            val wi = Class.forName("android.net.wifi.WifiInfo")
            runCatching { hook(wi.getMethod("getSSID")).intercept { "\"CHT-WiFi\"" } }
            runCatching { hook(wi.getMethod("getBSSID")).intercept { "02:11:22:33:44:55" } }
        }
        runCatching {
            val wm = Class.forName("android.net.wifi.WifiManager")
            runCatching { hook(wm.getMethod("getScanResults")).intercept { emptyList<Any>() } }
        }
    }

    /** 让目标应用看到台北时区 */
    private fun hookTimeZone(pkg: String) {
        val tz = java.util.TimeZone.getTimeZone(Targets.TIMEZONE)
        hook(java.util.TimeZone::class.java.getMethod("getDefault")).intercept { tz }
    }

    /** SIM / 网络国家 */
    private fun hookTelephony(pkg: String) {
        val tm = Class.forName("android.telephony.TelephonyManager")
        listOf("getSimCountryIso", "getNetworkCountryIso").forEach { name ->
            val m = tm.getMethod(name)
            hook(m).intercept { chain ->
                Targets.REGION.lowercase()
            }
        }
    }
}
