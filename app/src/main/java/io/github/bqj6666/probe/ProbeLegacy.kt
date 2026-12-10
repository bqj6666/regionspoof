package io.github.bqj6666.probe

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.callbacks.XC_LoadPackage

/** 传统 API 探针：只打日志 */
class ProbeLegacy : IXposedHookLoadPackage {
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        android.util.Log.e("RegionSpoof", "PROBE_LEGACY ${lpparam.packageName}")
    }
}
