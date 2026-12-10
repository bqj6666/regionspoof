package io.github.bqj6666.probe

import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

/** 最小探针：只打日志，验证 LSPosed 能否加载本模块 */
class Probe : XposedModule() {
    override fun onModuleLoaded(param: ModuleLoadedParam) {
        android.util.Log.e("RegionSpoof", "PROBE_MODULE_LOADED")
    }

    override fun onPackageReady(param: PackageReadyParam) {
        android.util.Log.e("RegionSpoof", "PROBE_PACKAGE ${param.packageName}")
    }
}
