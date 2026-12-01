# 界面设计与架构约定

## UI 层：Kotlin + Jetpack Compose + Miuix 单 Activity 架构

- **扁平双层信息架构**：单一 [MainActivity.kt](file:///Users/island/codebases/weight-tracker-android/app/src/main/java/org/freeyourgadget/weightrecorder/MainActivity.kt) 承载 [WeightTrackerApp.kt](file:///Users/island/codebases/weight-tracker-android/app/src/main/java/org/freeyourgadget/weightrecorder/ui/compose/WeightTrackerApp.kt)，底部导航栏精炼为 **概览 / 记录 / 设置** 三栏，所有瞬态操作（蓝牙寻秤、设备控制、记录详情、滚轮时间选择、版本更新）均在当前页面通过 Miuix `WindowBottomSheet` / `WindowDialog` 闭环。
- **首屏 6 态蓝牙胶囊与首次引导舞台**：`DeviceStatusCapsule` 显式表达「未绑定 / 缺少权限 / 蓝牙关闭 / 已暂停 / 守候唤醒 / 已连接」6 种状态并提供一键刷新重连（`ScaleService.ACTION_ENSURE`）；未绑秤且无历史数据时呈现零干扰三步引导舞台。
- **一体化体重与昼夜双曲线主舞台**：打通主读数、同段涨跌对比、昼夜双摘要（可点击单看晨/晚曲线）、自然手势趋势图（点选快照 + 直接左右拖动浏览历史 + 一键回今天）与紧凑统计底栏。
- **实时称重全屏台与即时生效设置**：`LiveWeighingOverlay` 在重量稳定锁定时直接呈现同段差值与 Webhook 实时回执；设置页采用「时段与开关即时生效 + Webhook URL 内联校验保存」策略，彻底消除遗忘保存问题。

## 分层架构（底层 100% 无损兼容）

严格保持 `weight.db`（v2）、`SharedPreferences("settings")`、Webhook 契约、`ScaleService` 与 `WebhookWorker` 100% 兼容，支持老用户无损覆盖升级：

- `domain/`：`WeightRecord`、`RecordState`、`WeighingPeriods`、`ChartWindow`、`WeightStats`、`ScaleProtocol`、`WebhookContract`。
- `data/`：`WeightDatabase`、`WeightRepository`、`SettingsRepository`。
- `sync/`：`WebhookTransport`、`AppEvents`、`AppUpdateManager`。
- `ble/`：`ScaleScanner`、`ScaleConnectionManager`、`LiveWeighingLauncher`、`Notifications`。
- `ui/compose/`：`WeightTheme`、`WeightAppController`（`StateFlow<WeightUiState>`）、`WeightTrackerApp`、`screens/*`、`components/*`。
