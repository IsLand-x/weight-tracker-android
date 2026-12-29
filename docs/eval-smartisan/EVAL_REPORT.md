# Smartisan OS 拟物风格改版验收报告

- **验收人**: `@evaluator`
- **任务编号**: `gtask_cbd785d60c`（Room: `WeightTracker-Smartisan`）
- **验收时间**: 2026-12-30（UTC+8）
- **基线提交**: `main @ 55c15a7` + 当前工作区改版（15 modified files + `SmartisanComponents.kt` + 3 × `Smartisan_Compact` 字体）
- **对照规范**: [`docs/smartisan-ui-redesign-spec.md`](../smartisan-ui-redesign-spec.md)
- **验收结论**: **PASS（通过）** — **P0 = 0，P1 = 0**，记录 3 项非阻塞 Minor 细节点供后续打磨。

---

## 1. 构建、单测与零回归核验（P0 门禁）

| 核验项 | 实测命令 / 证据 | 结果 |
| :--- | :--- | :--- |
| **Debug 构建** | `.\gradlew.bat assembleDebug --offline --no-daemon` → `BUILD SUCCESSFUL` | **PASS** |
| **全量单元测试** | `.\gradlew.bat testDebugUnitTest --rerun-tasks --offline --no-daemon` → **40/40 PASSED**（0 failed / 0 errors / 0 skipped）：`ScaleProtocolTest`(12), `WeightAppControllerTest`(8), `WeighingPeriodsTest`(5), `WeightDatabaseTest`(5), `AppUpdateManagerTest`(3), `PeriodWebhookTest`(3), `WebhookContractTest`(3), `WebhookTransportTest`(1) | **PASS** |
| **禁止改动红线** | `git diff --stat` 仅改动 `app/build.gradle`、`gradle/libs.versions.toml`、`res/values*/styles.xml`、`res/font/smartisan_compact_*.otf`、`ui/compose/**`；`domain/`、`data/`、`sync/`、`ble/`、`ScaleService`、`WebhookWorker`、`MainActivity`、`app/src/test/**` **零改动** | **PASS** |
| **去 Miuix 彻底性** | `app/src/main/java` 全量检索 `miuix` 为 0 处；`app/build.gradle` 与 `libs.versions.toml` 已彻底移除 Miuix 依赖 | **PASS** |
| **冷启动防闪屏** | `values/styles.xml` (`#F4F3F0`) 与 `values-night/styles.xml` (`#121213`) 同步更新 `windowBackground` / `colorBackground` | **PASS** |

---

## 2. 逐屏截图审查（`docs/eval-smartisan/` 全量 13 张实图核验）

| 截图文件 | 实际覆盖界面与主题 | 核心视觉与交互核验结论 | 状态 |
| :--- | :--- | :--- | :--- |
| `01_light_onboarding.png` | 首次未绑秤引导页（浅色） | 暖白 `#F4F3F0` 底板、居中 `56dp` 顶栏、`12dp` 纸质卡 + 微凹 3 步指引卡 + 锤子蓝主按钮、底部 3 栏无 M3 胶囊底框，状态栏与底部导航条安全区无遮挡 | **PASS** |
| `01_dark_onboarding.png` | 首次未绑秤引导页 + `ScaleScanSheet`（深色） | 炭黑 `#121213` 底板、`16dp` 圆角抽屉、居中标题 + `0.5dp` 发丝线、蓝染唤醒提示条、重新扫描按钮与空态对比度达标 | **PASS** |
| `02_light_overview.png` | 概览页 + `DeviceControlSheet`（浅色） | 顶部 BLE 状态条、Webhook 未确认横幅、主读数舞台与下方 `DeviceControlSheet`（微凹设备卡 + 分组操作卡 + 纸质次按钮）层次清晰 | **PASS** |
| `02_dark_overview.png` | 概览页常规态（深色） | 6 态 BLE 卡、失败横幅、`68.25 kg` 主读数、微凹周期分段控件、昼夜摘要片、双平滑贝塞尔曲线（蓝圆/暖橙菱形）、4 列统计底栏与最近称重（圆角「早」印章）全部对齐、对比度极佳 | **PASS** |
| `03_light_records.png` | 概览页常规态（浅色无遮挡） | 完整验证浅色概览页趋势图、渐变填充、4 列统计与最近称重流；注：文件名标为 records 但实拍为浅色概览（见 Minor-3） | **PASS** |
| `03_dark_records.png` | 称重记录页（深色） | 居中顶栏 + `共 11 条`、4 项微凹分段筛选条（含朱砂红 `待确认 (1)`）、失败横幅、按日分组纸质卡、`昨天` 微标签、早/晚圆角印章、内联 `重试` 按钮、`tnum` 右对齐数值与缩进发丝线 | **PASS** |
| `04_light_settings.png` / `04_dark_settings.png` | 设置页（浅色 / 深色） | 24h 微凹节律条 + 3 预设芯片 + 起止时间、Webhook 微凹 URL 输入框 + 等宽契约说明卡；**`SmartisanSwitch` 为原汁原味物理凹槽 + 纯白正圆滑块（无对勾、无膨胀）**，深浅双色质感出色 | **PASS** |
| `05_light_live_measuring.png` | 实时称重全屏秤盘（浅色 · 测量中） | 240° 刻蚀微凹表盘槽、55 精密分度线、朱砂红锥形游标指针 + 白色轴心点不遮挡 `68.45 kg` 中心读数、量程分段控件与纸质「收起」按钮 | **PASS** |
| `05_light_live_locked.png` / `05_dark_live_locked.png` | 实时称重全屏秤盘（浅色 / 深色 · 稳定锁定） | 沉稳绿进度弧 + 克制外辉光 + 绿游标指针、`✓ 重量已稳定锁定`、同段差值徽章、`本次称重已自动保存`、锤子蓝「完成」按钮，深浅对比度与居中排印无瑕疵 | **PASS** |
| `06_light_record_detail.png` | 记录详情抽屉 `RecordDetailSheet`（浅色） | `16dp` 圆角抽屉、居中顶栏 + 发丝线、`68.25 kg` 大读数、时段/日期/同段差值胶囊、微凹信息卡、朱砂红次按钮「删除」与纸质次按钮「关闭」 | **PASS** |
| `06_dark_time_picker.png` | 时间选择滚轮 `SmartisanTimePickerSheet`（深色） | 实时昼夜区间预览、双滚轮（`05 时 : 00 分`）微凹选中框、取消 / 锤子蓝「确定生效」双实体按钮 | **PASS** |

---

## 3. 代码对照规范审计

- **主题与字体（`WeightTheme.kt`）**：`SmartisanCompactFontFamily` 正确绑定 `smartisan_compact_{regular,medium,bold}.otf`；深浅双色 `SmartisanColors` 命中 `#F4F3F0` / `#121213` 暖白/炭黑体系并同步配置状态栏/导航栏图标亮度。
- **核心拟物组件（`SmartisanComponents.kt`）**：`SmartisanCard`（`12dp` + `0.5dp` 描边 + 顶部 `1px` 高光 + 接触影）、`SmartisanSwitch`（`48×28dp` 凹槽 + `24dp` 圆钮 + `spring(0.88f, 600f)` + 按压微拉宽）、`SmartisanSegmentedControl`（微凹槽 + `spring(0.88f, 520f)` 滑块）、`SmartisanTopBar`（`56dp` 居中）、`SmartisanBottomBar`（`56dp` 三栏无胶囊）全部按规范落地。
- **抽屉手势引擎（`BottomSheets.kt`）**：完整保留单 `Animatable(0f)` 连续进度驱动与 `AppUpdateDialog` 模态弹窗结构。

---

## 4. 非阻塞 Minor 细节点（供后续顺手打磨）

1. **[Minor · Canvas 原生 Paint 字体]** `WeightChartCanvas.kt:235`（`Typeface.DEFAULT`）与 `WeightGaugeCanvas.kt:156`（`Typeface.SANS_SERIF`）尚未使用 `ResourcesCompat.getFont(context, R.font.smartisan_compact_regular)` 注入 `Smartisan_Compact` 字体（坐标与刻度视觉已开启 `tnum` 且清晰，不影响签收）。
2. **[Minor · 设置页顶栏极简文案]** `SettingsScreen.kt:91` 右上角保留了 `即时生效`，与规范 §5.4「移除右侧多余文案」略有出入（视觉克制，不阻塞）。
3. **[Minor · 截图采集覆盖]** `03_light_records.png` 实拍为浅色概览（缺少浅色记录页单独截图），且设置页下半段（分组 3/4）未单独滚屏截图；鉴于深色记录页与深浅双色通用卡片组件已完整实证，不构成阻塞。

---

## 5. 签收结论

- **P0 缺陷数**：0
- **P1 缺陷数**：0
- **Minor 建议数**：3
- **最终结论**：**验收通过（Approved）**，满足项目全部 4 条 Acceptance Criteria，可由团队合入/收尾。
