package io.github.bqj6666.regionspoofv2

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
        android.util.Log.e("RegionSpoof", "MODULE_LOADED scope=${Targets.packages}")
    }

    override fun onHotReloading(param: HotReloadingParam): Boolean = false  // 不支持热重载，强制走冷加载

    override fun onHotReloaded(param: HotReloadedParam) {}

    override fun onPackageReady(param: PackageReadyParam) {
        val pkg = param.packageName
        // 诊断：任何被注入的进程都打一行，用来区分“模块没加载”与“作用域没命中”
        android.util.Log.e("RegionSpoof", "onPackageReady: $pkg")
        if (pkg !in Targets.packages) return
        android.util.Log.e("RegionSpoof", "HOOKING $pkg -> ${Targets.REGION}/${Targets.LOCALE}")
        runCatching { hookWearCountry(pkg) }
        runCatching { hookLocale(pkg) }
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

    /** 让目标应用看到 zh-TW，从而把国家算成 TW */
    private fun hookLocale(pkg: String) {
        val target = java.util.Locale.forLanguageTag(Targets.LOCALE)
        val getDefault = java.util.Locale::class.java.getMethod("getDefault")
        hook(getDefault).intercept { target }
        val cfgLocales = Class.forName("android.content.res.Configuration")
            .getMethod("getLocales")
        hook(cfgLocales).intercept { android.os.LocaleList(target) }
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
