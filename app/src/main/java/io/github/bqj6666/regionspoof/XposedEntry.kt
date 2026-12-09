package io.github.bqj6666.regionspoof

import android.content.res.Resources
import android.telephony.TelephonyManager
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam

/**
 * 极简地区伪装：仅对 scope.list 里的包生效，任何 hook 失败都静默跳过。
 * 三个读取点：
 *  1) Settings.Global.getString(cr, "wear_companion_locale_country")
 *  2) Configuration 的 locale
 *  3) TelephonyManager 的 SIM/网络国家
 */
class XposedEntry : XposedModule() {

    override fun onPackageLoaded(param: PackageLoadedParam) {
        val pkg = param.packageName
        if (pkg !in Targets.packages) return
        runCatching { hookWearCountry(pkg) }
        runCatching { hookLegalCountry(pkg) }
        runCatching { hookTelephony(pkg) }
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

    /** Health 自己持久化的法律国家（LegalCountry），默认会写成 CN */
    private fun hookLegalCountry(pkg: String) {
        val cls = Class.forName("android.app.SharedPreferencesImpl")
        val getString = cls.getMethod("getString", String::class.java, String::class.java)
        hook(getString).intercept { chain ->
            val key = chain.args.getOrNull(0) as? String
            if (key == "LegalCountry") Targets.REGION else chain.proceed()
        }
    }

    /** SIM / 网络国家 */
    private fun hookTelephony(pkg: String) {
        val tm = Class.forName("android.telephony.TelephonyManager")
        listOf("getSimCountryIso", "getNetworkCountryIso").forEach { name ->
            val m = tm.getMethod(name)
            hook(m).intercept { chain ->
                chain.thisObject?.let { m.name }
                Targets.REGION.lowercase()
            }
        }
    }
}
