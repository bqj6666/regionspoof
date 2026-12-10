package io.github.bqj6666.regionspoofv4

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

/** 仅为让模块成为可启动应用（LSPosed 对纯空壳 APK 支持不佳） */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this)
        tv.text = "RegionSpoof\n作用域：Fitbit / Wear 伴侣\n伪装地区：${Targets.REGION} (${Targets.LOCALE})"
        tv.textSize = 16f
        setContentView(tv)
    }
}
