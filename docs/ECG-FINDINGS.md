# ECG 地区限制排查记录（结论：网络出口地区决定）

## 最终结论

Pixel Watch 5 的 ECG 可用性由 **服务端按「网络出口地区 + 账号档案」** 判定，客户端地区字段不参与。

- 出口为 **德国（DE）节点** → `afib-ecg/onboarding` 正常渲染，引导与设置成功
- 出口为 **台湾（TW）节点** → 稳定返回「你所在的地區不支援這項功能」
- 出口为 **新加坡机房（FDCservers）** → 同样被拒

这与客服口径（「台湾支持」）不一致：实际名单里该机型对 TW 未开放。

## 判定入口

    https://fitbit.google.com/afib-ecg/onboarding?webview=true&authenticated=true&auth=google

- 承载界面：`com.fitbit.FitbitMobile/com.fitbit.webviewcomms.impl.ui.WebFrameActivity`
- 页面由服务端渲染，URL 不带任何地区参数 → 地区来自账号会话与出口网络

## 关键证据

| 项 | 值 |
|---|---|
| 手表设备国家 | TW（`wear_companion_locale_country`） |
| 手表 locale / 时区 | zh-TW / Asia-Taipei |
| 账号地区、Play、付款资料 | 台湾 |
| 台湾住宅出口 IP | `103.127.219.82`（Pittqiao, ASN 131642） |
| 新加坡机房出口 | `50.7.21.164`（FDCservers） |
| Fitbit 能力库 | `/data/data/com.fitbit.FitbitMobile/files/accounts/1/capabilities_database` |

能力表中的相关位（共 25 条，代表项）：

    1  health_guardian_features_eligible
    1  health_guardian_full_experience
    1  is_pha_full_app_eligible
    0  user_is_in_US

`user_is_in_US` 曾被手动置 1 测试，无效（服务端会重算，且不是该功能判据）。

## 模块（RegionSpoof）结论

- 注入**是成功的**：以「写标记文件」验证，`/sdcard/Android/data/<目标包>/files/regionspoof_injected.txt` 出现即注入成功
- 之前「日志全空」是误判：libxposed 模块不写 `modules_*.log`，只有 `verbose_*.log` 中的 `ClassNotFoundException` 才是加载失败信号
- 覆盖的 hook：`Locale.getDefault`、`LocaleList.getDefault`、`Configuration.getLocales`、`TimeZone.getDefault`、`Settings.Global(wear_companion_locale_country)`、`TelephonyManager` 的 SIM/网络国家与 MCC/MNC、`getLine1Number`、`SubscriptionInfo.getCountryIso`、`CellIdentity` MCC/MNC、`ServiceState.getOperatorNumeric`、`LocationManager.getLastKnownLocation`、`WifiInfo` SSID/BSSID、`WebView.loadUrl`（记录 URL）
- 这些 hook 对 ECG 结果**无影响**（服务端不读），仅对客户端展示型功能有效

## 复现步骤（换设备 / 重装时）

1. 手机出口切到**德国节点**（或任一已开放地区）
2. 关闭手表全局代理：`adb shell settings put global http_proxy :0`
3. 手表与手机连同一 Wi-Fi（或手机共享网络）
4. Health → ECG，按引导完成一次设置
5. 测量时手表戴紧、静止

## 回滚 / 备注

- 模块作用域：`com.fitbit.FitbitMobile`、`com.google.android.apps.wear.companion`、`com.google.android.apps.healthdata`
- 模块仓库：https://github.com/bqj6666/regionspoof
- 能力库备份：`/data/local/tmp/cap2.db.bak`
- 手表应用备份：`/storage/emulated/0/watch-backup/20261209-1315/`
