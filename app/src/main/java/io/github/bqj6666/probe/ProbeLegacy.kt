package io.github.bqj6666.probe

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.io.File

/**
 * 传统 API 探针：不依赖日志，直接把注入痕迹写成文件（目标应用自己的外部目录）。
 * 文件存在 = 注入成功。
 */
class ProbeLegacy : IXposedHookLoadPackage {
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        runCatching {
            val dir = File("/sdcard/Android/data/" + lpparam.packageName + "/files")
            dir.mkdirs()
            File(dir, "regionspoof_injected.txt")
                .writeText("injected ${lpparam.packageName} at ${System.currentTimeMillis()}\n")
        }
        android.util.Log.e("RegionSpoof", "PROBE_LEGACY ${lpparam.packageName}")
    }
}
