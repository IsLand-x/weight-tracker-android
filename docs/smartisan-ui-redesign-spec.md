# 体重记录 App（weight-tracker-android）Smartisan OS 拟物风格全面改版规范

- **文档版本**: v1.0（全面 UI 改版设计规范）
- **负责人**: `@designer`
- **任务编号**: `gtask_37334be00d`（Room: `WeightTracker-Smartisan`）
- **目标仓库**: `C:\Users\IsLand\Desktop\codebases\weight-tracker-android`（基准：`main @ 55c15a7 / v1.4.1`，Kotlin + Jetpack Compose）
- **上游风格基准**:
  - 深度锤化规范：`D:\SmartisanPort-Mi15\work\design\lineage24-settings-systemui-spec.md`
  - Phase 1 色板与拟物基础：`D:\SmartisanPort-Mi15\work\design\phase1-visual-and-overlay-spec.md`
  - Phase 2 交互与动效参数：`D:\SmartisanPort-Mi15\work\design\phase2-interactions-and-motion.md`
  - 原厂字体资产：`D:\SmartisanPort-Mi15\outputs\vendor_smartisan\fonts\Smartisan_Compact-{Thin,Light,Regular,Medium,Bold,Heavy}.otf`
- **功能零回归红线**: 本次改版仅重构 UI 视觉与交互表现层（`ui/compose/**`、`res/font/**`、`res/values*/styles.xml`），**严禁改动** `domain/`、`data/`、`sync/`、`ble/`、`ScaleService`、`WebhookWorker`、`MainActivity` 的 BLE 扫描/连接/实时读数、数据库（`weight.db` v2）与 Webhook 契约逻辑；现有全部单元测试必须继续通过。

---

## 1. 现有界面盘点与改版差距诊断

### 1.1 现有页面、组件与弹窗全量清单

| 层级 | 文件路径 | 承载内容与交互职责 | 当前风格特征（Miuix / HyperOS） | 锤化改版方向 |
| :--- | :--- | :--- | :--- | :--- |
| **主题与窗口** | `ui/compose/theme/WeightTheme.kt`、`res/values*/styles.xml` | 浅/深色板、`WeightAccentPalette`、状态栏/导航栏图标亮度、启动窗底色 | 冷灰蓝底 `#F5F6F9` / 深蓝黑 `#0B0D11`、系统默认字体 | 切换为暖白纸质底 `#F4F3F0` / 炭黑底 `#121213`、引入 `Smartisan_Compact` 与拟物光影 Token |
| **应用外壳** | `ui/compose/WeightTrackerApp.kt` | 底部三栏导航（概览/记录/设置）、Tab 切换、5 个弹窗/抽屉宿主、实时称重全屏浮层 | Miuix `NavigationBar`（偏高且选中指示偏现代扁平） | 替换为 `56dp` 纸质微抬升底栏 + 顶部 `0.5dp` 发丝线 + 精修几何图标 |
| **首屏 · 概览** | `ui/compose/screens/OverviewScreen.kt` | 顶栏、`UnboundWelcomeStage`（未绑秤且空库）、`DeviceStatusCapsule`（6 态 BLE）、`SyncAlertBanner`、`UnifiedWeightTrendStage`（主读数 + 周期 + 昼夜双摘要 + 趋势图 + 4 项统计）、最近 3 条称重 | Miuix `SmallTopAppBar` 左对齐、无描边圆角卡、`TabRowWithContour` | 居中 `56dp` 顶栏、带 `0.5dp` 外描边与微阴影的 `12dp` 纸质分组卡、微凹分段选择器、秤盘感大字排印 |
| **二级 · 记录** | `ui/compose/screens/RecordsScreen.kt` | 顶栏（含条数统计）、筛选条（全部/上午/下午/待确认）、条件失败横幅、按日分组列表、4 种筛选空态 | Miuix `Card` + 宽圆角筛选条 | 纸质分组卡片 + `0.5dp` 缩进发丝线 + 昼夜印章角标 + `tnum` 对齐 |
| **三级 · 设置** | `ui/compose/screens/SettingsScreen.kt` | 4 大分组：昼夜称重节律（24h 条 + 3 预设 + 起止时间）、Webhook 同步（总开关 + URL 内联保存 + 早晚分开关）、设备与权限健康度、关于与更新 | Miuix `SwitchPreference` / `ArrowPreference` / `TextField` | 严格对齐 `lineage24-settings-systemui-spec.md`：拟物物理凹槽开关 `SmartisanSwitch`、微凹输入框、实体纸质卡片 |
| **全屏 · 实时称重** | `ui/compose/screens/LiveWeighingOverlay.kt` + `components/WeightGaugeCanvas.kt` | 实时称重全屏台：时段标签、锁定提示、240° 表盘、同段差值、Webhook 实时回执条、100/110/200 kg 量程切换、完成/收起 | 扁平单色弧线表盘、纯圆角卡片 | 升级为**精密机械秤盘**：微凹刻度外环、精密分度线、`Smartisan_Compact` `tnum` 刻度与中心读数、朱砂红/强调色精密游标指针 |
| **画布 · 趋势图** | `components/WeightChartCanvas.kt` | 昼夜双平滑贝塞尔曲线、单击选点、长按触发、左右拖动历史窗口、「回到今天 ↺」 | 冷灰分割线、`Typeface.DEFAULT` 坐标文字 | `0.5dp` 暖灰虚线栅格、`Smartisan_Compact` `tnum` 刻度、锤子蓝/暖橙双曲线与克制渐变填充 |
| **通用组件** | `components/CommonComponents.kt`、`components/WeightIcons.kt` | `SplitWeightReadout`、`MiuixPillTag`、`DeviceStatusCapsule`、`SyncAlertBanner`、`MiuixRecordRow`、`PeriodTimelineBar`、5 个矢量图标 | `20dp` 大圆角胶囊、偏扁平描边 | 统一切换为 Smartisan 克制拟物组件体系（`SmartisanCard`、`SmartisanSwitch`、`SmartisanSegmentedControl`、`SmartisanButton` 等） |
| **抽屉与弹窗** | `components/BottomSheets.kt` | `RecordDetailSheet`（含二次确认删除）、`DeviceControlSheet`、`ScaleScanSheet`、`MiuixTimePickerSheet`、`AppUpdateDialog` | `28dp` 超大圆角悬浮抽屉、`26dp` 弹窗 | 改为 `SmartisanBottomSheet`（`16dp` 圆角 + `52dp` 经典顶栏与 `0.5dp` 发丝线）与 `SmartisanModalDialog`（`14dp` 圆角，对齐原厂 `menu_dialog.xml`），**保留现有单 `Animatable` 连续手势防闪屏物理引擎** |

---

## 2. 色彩系统（暖白 / 炭黑克制拟物双色色板）

严格继承 `phase1-visual-and-overlay-spec.md` 与 `lineage24-settings-systemui-spec.md` 的基准色板，**彻底杜绝 Material You（Monet）串色与冷蓝灰泛白感**。

### 2.1 全局表面与中性色 Token

| Token 名（`SmartisanColors`） | 浅色模式（Light · 暖白纸质） | 深色模式（Dark · 深邃炭黑） | 用途与层级 |
| :--- | :--- | :--- | :--- |
| `canvas` | `#F4F3F0` | `#121213` | 页面主底板、启动窗背景（`styles.xml` 同步更新防冷启动闪屏） |
| `card` | `#FFFFFF` | `#1C1C1E` | 分组卡片、抽屉主内容区、弹窗主体 |
| `cardPressed` | `#F5F4F0` | `#252529` | 列表项/卡片按压瞬间底色 |
| `elevated` | `#FAF9F7` | `#1A1A1D` | 顶栏、底栏、弹窗顶栏轻抬升表面 |
| `recessed` | `#ECEAE4` | `#242428` | 微凹分段槽底、输入框底、图标/状态次级底托、表盘轨道底 |
| `recessedPressed` | `#E3E1DA` | `#1C1C20` | 微凹按钮按下内陷底色 |
| `cardBorder` | `#DFDDD6` | `#2E2E32` | 卡片外框 `0.5dp` 发丝描边 |
| `hairlineDivider` | `#E8E6E0` | `#2A2A2E` | 卡片内部分隔线、顶栏/底栏 `0.5dp` 边界线 |
| `innerHighlight` | `#80FFFFFF` | `#0FFFFFFF` | 卡片/按钮顶部 `1px` 纸质受光高光边 |
| `contactShadow` | `#12000000` | `#33000000` | 卡片底部 `1dp` 实体接触阴影 |
| `textPrimary` | `#1F1F1F` | `#F2F1EE` | 主标题、体重读数、列表主文案（对比度 ≥ 13:1） |
| `textSecondary` | `#6E6D69` | `#9A9994` | 副标题、摘要、时间戳、坐标轴刻度（对比度 ≥ 4.8:1） |
| `textTertiary` | `#9E9C96` | `#68686E` | 占位符、禁用文案、次要单位、导航未选图标 |
| `chevron` | `#B5B3AD` | `#5E5E63` | 右侧纤细导航箭头 |
| `scrim` | `#52000000` | `#66000000` | 抽屉与模态弹窗遮罩 |

### 2.2 语义与昼夜强调色 Token

对齐锤子经典克制蓝、朱砂红及闪念胶囊克制五色调校，确保全状态前景/背景对比度 **≥ WCAG AA 4.5:1**：

| 语义角色 | 浅色主色 | 浅色淡染底 / 文字 | 深色主色 | 深色淡染底 / 文字 | 使用场景 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **主强调 / 上午（锤子蓝）** | `#3A6EE8`（边框 `#2754C2`） | `#EFF4FD` / `#2656C7` | `#5284F5`（边框 `#3A68D4`） | `#1A2842` / `#8CB4FF` | 主按钮、开关 ON、选中态、上午曲线/早间印章、BLE 守候态 |
| **下午 / 提醒（暖琥珀橙）** | `#D9822B` | `#FDF5EC` / `#A85E14` | `#EB9B47` | `#332515` / `#F5BA78` | 下午曲线/晚间印章、缺少权限/蓝牙关闭警告、同步中 |
| **成功 / 稳定（沉稳绿）** | `#3DA658` | `#EDF7F0` / `#25783B` | `#52BC6D` | `#162E1E` / `#7ED895` | BLE 已连接、称重稳定锁定、Webhook 已同步、权限已就绪 |
| **危险 / 异常（朱砂红）** | `#D43C33`（边框 `#B32D25`） | `#FDF1F0` / `#B52C24` | `#E65249`（边框 `#C43D35`） | `#361918` / `#F58B84` | 删除操作、Webhook 同步失败、表盘超量程警告 |

---

## 3. `Smartisan_Compact` 排印体系与等宽数字规范

### 3.1 字体资产接入方案（兼顾体积与原厂质感）

本地原厂资产位于 `D:\SmartisanPort-Mi15\outputs\vendor_smartisan\fonts\`（每个 `.otf` 约 `8.0 MB`）。为避免 APK 体积暴涨同时 100% 保证核心字重精度：
1. **推荐内嵌 3 个核心字重**至 `app/src/main/res/font/`（全小写下划线命名）：
   - `smartisan_compact_light.otf`（`FontWeight.Light`, 300）→ 专用于秤盘/首页大号体重读数，还原精密仪表盘呼吸感；
   - `smartisan_compact_regular.otf`（`FontWeight.Normal`, 400）→ 正文、摘要、时间戳、坐标刻度；
   - `smartisan_compact_medium.otf`（`FontWeight.Medium`, 500）→ 列表主标题、按钮、标签、底栏；
   - `smartisan_compact_bold.otf`（`FontWeight.Bold`, 700）→ 顶栏居中标题、弹窗标题、强强调数字。
   - *(若需严格控制 Release APK 体积 < 25MB，可先内嵌 `Regular + Medium + Bold`，大号体重读数以 `Regular` 替代 `Light`；并在运行时优先探测系统 `/system/fonts/Smartisan_Compact-*.otf` 以便在 SmartisanPort ROM 上零体积损耗复用全 6 字重。)*
2. **Compose `FontFamily` 绑定**：在 `WeightTheme.kt` 定义 `SmartisanCompactFontFamily`，注入全局 `Typography`；同时为 `WeightChartCanvas` 与 `WeightGaugeCanvas` 的原生 `android.graphics.Paint` 通过 `ResourcesCompat.getFont(context, R.font.smartisan_compact_regular)` 注入 `Typeface`，**严禁**残留 `Typeface.DEFAULT`。

### 3.2 字号、字重与 `tnum` 排印阶梯

| 排印角色 | 字重 | 字号 / 行高 | 字距 / 特性 | 使用场景 |
| :--- | :--- | :--- | :--- | :--- |
| **秤盘大读数（Gauge Hero）** | `Light (300)` 或 `Medium (500)` | 整数 `56sp` · 小数 `34sp` · 单位 `16sp` | `letterSpacing = -1.2.sp`, **`fontFeatureSettings = "tnum"`** | `WeightGaugeCanvas` 中心实时体重 |
| **首页主读数（Overview Hero）** | `Medium (500)` | 整数 `52sp` · 小数 `32sp` · 单位 `16sp` | `letterSpacing = -1.2.sp`, **`tnum`** | `OverviewScreen` 主舞台体重读数 |
| **详情页大读数（Detail Hero）** | `Medium (500)` | 整数 `46sp` · 小数 `28sp` · 单位 `15sp` | `letterSpacing = -1.0.sp`, **`tnum`** | `RecordDetailSheet` 顶部主读数 |
| **顶栏居中标题（Top Bar Title）** | `Bold (700)` | `19sp / 24sp` | 单行 `TextOverflow.Ellipsis` | 三大主屏顶栏 |
| **弹窗/抽屉标题（Sheet Title）** | `Bold (700)` | `16sp / 22sp` | 居中单行 | 所有 BottomSheet 与 ModalDialog |
| **列表体重数值（Row Weight）** | `Medium (500)` | 整数 `20sp` · 小数 `14sp` · 单位 `12sp` | **`tnum`** | `SmartisanRecordRow` 右侧读数 |
| **列表主标题（List Title）** | `Medium (500)` | `15sp / 20sp` | 最多 2 行，不挤压右侧控件 | 设置项、记录时间、设备名 |
| **分组小标题（Section Header）** | `Medium (500)` | `12sp / 16sp` | 上间距 `14dp`、下间距 `6dp`，左对齐卡片内文 | 「最近称重」「昼夜称重节律」等 |
| **正文 / 列表摘要（Body/Summary）** | `Regular (400)` | `13sp / 18sp` | 数字场景自动开 `tnum` | 设置说明、同步状态、空态文案 |
| **徽标 / 辅助信息（Caption/Tag）** | `Medium (500)` / `Regular (400)` | `11sp–12sp / 15sp` | 数值/日期一律 **`tnum`** | 涨跌差值、图表刻度、统计底栏、底栏标签 |

> **i18n 与宽屏防截断约束**：所有列表项左侧文本使用 `Modifier.weight(1f)`，允许最多 2 行折行，右侧控件（开关、时间值、状态标签）保持自然内容宽且不挤压左侧成单字竖排；横屏或大屏下主内容列最大宽度建议约束在 `560dp` 并居中对齐。

---

## 4. Smartisan 拟物基础组件规范（Compose 施工标准）

为彻底脱离 Miuix 扁平冷灰质感，在 `ui/compose/components/` 下构建统一且轻量的 Smartisan 拟物组件集（`SmartisanComponents.kt`）：

### 4.1 纸张质感分组卡片（`SmartisanCard`）与发丝分割线（`SmartisanDivider`）
- **外轮廓**：圆角 **`12dp`**（取代 Miuix `16–20dp`），左右页面边距 **`14dp`**。
- **材质三层叠加**：
  1. 底层接触影：`elevation = 1.dp`（或自定义底部 `1dp` `#12000000` / `#33000000` 柔和底边阴影）；
  2. 主体底色：`#FFFFFF`（浅）/ `#1C1C1E`（深）+ 四周 **`0.5dp` 发丝外描边** `#DFDDD6` / `#2E2E32`；
  3. 顶部受光边：在卡片内沿顶部绘制 `1px` 高光 `#80FFFFFF`（浅）/ `#0FFFFFFF`（深），呈现厚实铜版纸卡片质感。
- **组内发丝线（`SmartisanDivider`）**：厚度 **`0.5dp`**，颜色 `#E8E6E0`（浅）/ `#2A2A2E`（深）；浅色模式下可在下方附 `1px #66FFFFFF` 极微刻槽反光；无左侧图标项左右缩进 `16dp`，有左侧 `34dp` 印章/图标项左缩进 **`62dp`**（严格对齐主标题左缘）、右缩进 `16dp`。

### 4.2 拟物物理凹槽开关（`SmartisanSwitch` — 复刻 `SwitchEx`）
严格对齐 `lineage24-settings-systemui-spec.md` 第 3.4 节，**彻底替代 `Miuix SwitchPreference` 内置开关**：
- **精确尺寸**：轨道 **`48dp × 28dp`**（全圆端头 `14dp`），滑块正圆 **`24dp × 24dp`**（四周保留 `2dp` 物理内隙），外层触控热区 ≥ `48dp × 48dp`。
- **视觉细节（纯 Compose Canvas / Box 绘制，零位图锯齿）**：
  - **OFF 轨**：浅 `#D4D2CC → #E2E0DA` 垂直渐变 + `0.5dp #C4C2BA` 描边 + 顶部 `1dp #1F000000` 内凹阴影；深 `#27272C → #323238` + `0.5dp #404047` + 顶部 `1dp #40000000` 内阴影。
  - **ON 轨**：浅 `#3163DB → #4579F0` + `0.5dp #2754C2` + 顶部 `1dp #29000000` 内阴影；深 `#4577EB → #5A8CFA` + `0.5dp #3A68D4` + 顶部 `1dp #33000000` 内阴影。
  - **滑块 Thumb**：垂直微渐变 `#FFFFFF → #F3F2EE`（深 `#F2F1EE → #E2E1DC`）+ `0.5dp #24000000` 描边 + 顶部弧形受光高光 `#99FFFFFF` + 底部接触阴影 `0 1.5dp 2.5dp #2E000000`。**严禁在滑块内绘制对勾图标，ON/OFF 态滑块保持等径不膨胀**。
  - **按压与切换动效**：按压瞬间滑块沿水平微弹性拉宽至 `27dp × 24dp`，切换位移动效 `spring(dampingRatio = 0.88f, stiffness = 600f)`，伴随 `HapticFeedbackConstants.CLOCK_TICK` 触感。
  - **禁用态**：轨道 `alpha = 0.38f`，滑块 `alpha = 0.50f`。

### 4.3 微凹分段选择器（`SmartisanSegmentedControl`）
替代所有 `TabRowWithContour`（周期切换、记录筛选、表盘量程）：
- **外槽**：高 **`36dp`**，圆角 **`10dp`**，内边距 `2.5dp`，背景 `#E8E6E0`（深 `#222226`）+ `0.5dp` 边框 `#D8D6CE`（深 `#323238`）+ 顶部 `1dp` 轻内阴影 `#14000000`（深 `#2E000000`）。
- **选中滑块**：圆角 **`7.5dp`**，背景 `#FFFFFF`（深 `#323237`）+ `0.5dp` 边框 `#D4D2CA`（深 `#45454D`）+ `1dp` 轻底影；左右切换使用 `spring(dampingRatio = 0.88f, stiffness = 500f)` 平滑滑动。
- **文字**：选中 `#1F1F1F` / `#F2F1EE`（`13sp Medium`），未选 `#6E6D69` / `#9A9994`（`13sp Regular`），单行 `maxLines = 1`。

### 4.4 拟物实体按钮（`SmartisanButton` & `SmartisanMicroPill`）
- **主按钮（Primary）**：高 `46dp`（迷你按钮 `32dp`），圆角 **`10dp`**，锤子蓝垂直微渐变 `#4579F0 → #3163DB`（深 `#5A8CFA → #4577EB`）+ `0.5dp #2754C2` 描边 + 顶部 `1px #26FFFFFF` 高光，白字 `15sp Medium`。
- **次按钮（Secondary · 纸质微凹）**：同高与圆角，垂直微渐变 `#FFFFFF → #F2F0EB`（深 `#2A2A2F → #222226`）+ `0.5dp #D4D2CA`（深 `#3A3A40`）描边，按压态切为 `#E8E6E0`（深 `#1C1C20`）并叠加顶部 `1dp` 内阴影。
- **高危按钮（Danger · 朱砂红）**：`#DF463D → #C9332A`（深 `#ED5C53 → #D9453C`）+ `0.5dp #A82820` 描边，白字 `15sp Medium`。
- **按压反馈**：所有实体按钮按下时 `scale 0.97x`（`90ms`, `FastOutSlowIn`），松手 `spring(dampingRatio = 0.88f, stiffness = 560f)` 回弹。

### 4.5 锤子式紧凑顶栏（`SmartisanTopBar`）与精致底栏（`SmartisanBottomBar`）
- **顶栏（`SmartisanTopBar`）**：
  - 固定内容高度 **`56dp`**（叠加 `statusBarsPadding()`），废除任何大标题折叠留白。
  - 背景 `#FAF9F7`（深 `#1A1A1D`），底部 `0.5dp` 发丝线 `#E4E2DC`（深 `#2E2E32`）；当列表向下滚动（`canScrollBackward`）时自动平滑浮现 `2dp` 极轻底部投影（`#10000000`）。
  - 标题严格**水平居中**（`Smartisan_Compact-Bold 19sp`），右侧预留精简动作位（`paddingEnd = 14dp`），严禁出现角标 Logo、版本号徽章或教学废话。
- **底栏（`SmartisanBottomBar`）**：
  - 固定内容高度 **`56dp`**（叠加 `navigationBarsPadding()`），背景 `#FAF9F7`（深 `#1A1A1D`），顶部 `0.5dp` 发丝线 `#E4E2DC`（深 `#2E2E32`）+ 紧贴下方 `1px` 极轻高光。
  - 三栏等宽：**概览 / 记录 / 设置**。
  - 图标 `22dp × 22dp` + `3dp` 间距 + `10.5sp Medium` 标签；选中色 `#3A6EE8`（深 `#5284F5`），未选色 `#8A8882`（深 `#7C7C82`）。**不加 Material 3 大胶囊底框**；点击切换时图标执行轻巧按压缩放 `1.0 → 0.92 → 1.0`（`spring(0.86f, 560f)`）+ `CLOCK_TICK`。
  - **矢量图标精修（`WeightIcons.kt`）**：保持轻量手绘 `ImageVector` 零额外图标库依赖，线宽收细至 `1.75f` 增强精密工业感，并为三个 Tab 补充 `Filled` 激活变体（实心微层次）以拉开选中/未选辨识度。

---

## 5. 逐屏视觉与交互改版细则

### 5.1 概览页（`OverviewScreen.kt`）

1. **顶栏**：居中标题「体重记录」，无多余副标题或角标。
2. **首次未绑秤引导舞台（`UnboundWelcomeStage`）**（仅在 `UNBOUND && allRecords.isEmpty()` 时显示）：
   - 单张 `SmartisanCard`（内边距 `20dp × 22dp`）：顶部 `48dp × 48dp` 圆角 `12dp` 拟物秤图标托盘（浅 `#EFF4FD` + `0.5dp #C7D9FA` 描边 / 深 `#1A2842` + `0.5dp #2C436E`）。
   - 标题「连接蓝牙体重秤」（`18sp Bold`）+ 一句克制说明（`13sp Regular`，不堆砌营销形容词）。
   - 内嵌微凹步骤卡（`recessed` 背景、`10dp` 圆角、`0.5dp` 描边，`14dp` 内边距）：3 步序号圆标（`20dp` 圆角方/圆徽章 `tnum`）+ 标题与单行说明。
   - 底部 `46dp` 锤子蓝 `SmartisanButton("开始搜索体重秤")` + 底部 `11sp` 兼容协议脚注。
3. **首屏 6 态蓝牙状态条（`DeviceStatusCapsule`）**：
   - 从 `20dp` 冷白圆胶囊重构为 **`12dp` 圆角 `SmartisanCard`**（水平内边距 `14dp`，垂直 `11dp`），左中右三段结构：
     - **左侧指示灯（`20dp` 容器）**：外环 `14dp` 微凹底座（`recessed`），内芯 `8dp` 实体灯珠（带 `1px` 顶高光）；`LISTENING` 态增加柔和呼吸光晕（`alpha 0.25 → 0.85, 1400ms`）。
     - **中栏**：第一行设备名/状态主标题（`14sp Medium`），第二行精简状态说明（`12sp Regular`, `textSecondary`）。
     - **右侧操作按钮**：高度 **`30dp`**、圆角 **`7dp`** 的拟物小胶囊按钮（`SmartisanMicroPill`），遵循以下 6 态规范：

| `ScaleLinkState` | 灯珠颜色与动效 | 主标题 | 副文案 | 右侧按钮文案与样式 |
| :--- | :--- | :--- | :--- | :--- |
| `UNBOUND` | 哑灰 `#9E9C96`（静止） | 尚未绑定体重秤 | 绑定后上秤自动唤醒记录 | `绑定设备`（锤子蓝主样式） |
| `PERMISSION_MISSING` | 暖橙 `#D9822B`（静止） | `$deviceName · 缺少权限` | 授权蓝牙权限后自动监听 | `去授权`（暖橙淡染 + `0.5dp` 橙描边） |
| `BLUETOOTH_OFF` | 暖橙 `#D9822B`（静止） | `$deviceName · 蓝牙未开` | 开启系统蓝牙后自动恢复 | `开启蓝牙`（暖橙淡染 + `0.5dp` 橙描边） |
| `PAUSED` | 哑灰 `#9E9C96`（静止） | `$deviceName · 已暂停` | 开启监听后踩秤自动记录 | `恢复监听`（锤子蓝主样式） |
| `LISTENING` | 锤子蓝 `#3A6EE8`（呼吸） | `$deviceName` | 守候上秤中 · 轻踩亮屏连接（刷新时：正在搜索唤醒信号…） | 刷新图标 + `重连` / `唤醒中`（微凹纸质次按钮） |
| `CONNECTED` | 沉稳绿 `#3DA658`（常亮） | `$deviceName` | 已连接秤面 · 实时同步就绪（刷新时：已刷新低延迟链路） | 刷新图标 + `刷新`（沉稳绿淡染 + `0.5dp` 绿描边） |

4. **条件式 Webhook 失败横幅（`SyncAlertBanner`）**：
   - `12dp` 圆角，浅 `#FDF1F0` + `0.5dp #F0C7C3` 描边 / 深 `#361918` + `0.5dp #5C2B28`；左侧 `7dp` 朱砂红点，中间简洁文案（`N 条记录同步未确认`），右侧朱砂红 `查看重试 ›` / `去处理 ›`。
5. **一体化秤盘读数与趋势舞台（`UnifiedWeightTrendStage`）**：
   - 承载于单张 `SmartisanCard`（内边距 `16dp`），从上到下 6 层严格对齐：
     1. **顶部元信息行**：左侧「最新体重」或高亮蓝「选中快照」+ `MM月dd日 HH:mm`（`tnum`）+ `● 上午` / `◆ 下午`；右侧在非选中态显示极简同步状态（`✓ 已同步` / `! 未确认` / `同步中` / `本机`），选中态显示两个 `26dp` 高小胶囊「详情」「返回最新」。
     2. **主读数与同段差值行**：左侧 `SplitWeightReadout`（`52sp` `Smartisan_Compact-Light/Medium` 整数 + `32sp` 小数 + `16sp kg`，全部 `tnum`），右侧右对齐同段涨跌纸质小标签（`较前次上午 -0.35 kg`，浅淡染底 + `0.5dp` 语义描边），必要时下方附一行 `11sp` `较上次称重`。
     3. **周期分段选择器**：`SmartisanSegmentedControl`（`近 7 天 | 近 30 天 | 近一年`）。
     4. **昼夜双摘要切换片**：左右等宽 2 张 `10dp` 圆角内嵌卡片（间距 `8dp`）：默认态 `recessed` 背景 + `0.5dp` 边框；点击单看该曲线时切为蓝/橙淡染底 + `1dp` 语义描边 + 右上角「单看中」微标签；均值数字开启 `tnum`。
     5. **趋势图画布（`WeightChartCanvas`）**：
        - 顶栏左：日期范围 `yyyy.MM.dd — yyyy.MM.dd`（`11.5sp tnum`）；顶栏右：非今日时显示蓝底小胶囊「回到今天 ↺」，今日时仅显示极淡单行提示「点选 · 滑动历史」。
        - 绘图区高 `184dp`：水平 4 条 `0.5dp` 暖灰虚线（底线实线），Y/X 轴文字使用 `Smartisan_Compact` `10.5sp tnum`；上午曲线 `#3A6EE8`/`#5284F5`（线宽 `2.4dp`，渐变面积 `12% → 0%`，空心圆点 `3.8dp`）；下午曲线 `#D9822B`/`#EB9B47`（线宽 `2.4dp`，空心菱形点 `4.0dp`）；未聚焦曲线压暗至 `15%` 透明度；选中点绘制 `1dp` 竖向准星线 + `11dp` 柔和外环 + `5.5dp` 实心描边点。
        - 空态（无记录 / 该区间无记录）：居中单行 `13sp` `textSecondary` 提示，不加花哨插画。
     6. **紧凑统计底栏**：上方 `0.5dp` `SmartisanDivider`，下方 4 列等宽（区间最低 / 区间均值 / 区间最高 / 早晚均差或记录次数），标签 `11sp textSecondary`，数值 `14sp Medium tnum`。
6. **最近称重流**：
   - 分组头左「最近称重」（`12sp Medium`），右「全部 N 条 ›」（`12.5sp Medium`, 锤子蓝）。
   - `SmartisanCard` 内展示最近 3 条 `SmartisanRecordRow`（组内 `0.5dp` 缩进发丝线）；空库时展示简洁两行提示「等待首次上秤记录」。

### 5.2 实时称重全屏秤盘台（`LiveWeighingOverlay.kt` + `WeightGaugeCanvas.kt`）

这是整个 App 最能体现锤子「工业设计仪器感」的王牌界面：
- **底板**：`canvas`（浅 `#F4F3F0` / 深 `#121213`），`statusBarsPadding()` + `navigationBarsPadding()`。
- **顶栏**：左「实时称重」（`19sp Bold`），右时段印章标签（`● 上午时段` / `◆ 下午时段`，圆角 `7dp` + `0.5dp` 描边）。
- **核心机械秤盘卡（`SmartisanCard`）**：
  - 顶部状态徽章：`✓ 重量已稳定锁定`（沉稳绿淡染 + 描边）或 `请保持平稳站立…`（微凹灰底）。
  - **`WeightGaugeCanvas` 精密拟物升级**：
    - **外层微凹轨道槽**：240° 圆弧（起角 `150°`，扫角 `240°`），槽宽 `12dp`，底色 `recessed`（`#E6E4DE` / `#242428`），叠加 `0.5dp` 轨道内外边界细描边，营造刻蚀仪表槽质感。
    - **进度弧**：称重中 `#3A6EE8`/`#5284F5`、稳定锁定 `#3DA658`/`#52BC6D`、超量程 `#D43C33`/`#E65249`；锁定时叠加一层极克制的 `12%` 柔和外辉光。
    - **精密分度线**：外缘内侧绘制 50/55 等分精密刻度（主刻度 `10dp` 长 × `1.5dp` 宽，中刻度 `6.5dp × 1dp`，细刻度 `3.5dp × 0.75dp`），主刻度数字使用 `Smartisan_Compact` `10sp tnum`。
    - **精密机械游标指针**：在进度端头绘制锤子朱砂红（稳定态切沉稳绿）纤细锥形指针（自轨道外沿 `+3dp` 指向内侧 `-18dp`），轨道交点处配 `4dp` 暖白金属轴心圆点 + `0.5dp` 描边，绝不遮挡中心大数字。
    - **中心读数**：`56sp` `Smartisan_Compact-Light/Medium` 整数 + `34sp` 小数 + `16sp kg`（`tnum`），下方 `11.5sp tnum`「量程 0 – 110 kg」。
    - **指针物理阻尼**：`spring(dampingRatio = 0.86f, stiffness = 260f)`，平稳跟随无鬼畜抖动；锁定瞬间触发 `LONG_PRESS` 触感。
  - **锁定后同段差值与回执条**：
    - 差值徽章（`较前次上午 -0.25 kg`）。
    - 回执纸条（圆角 `9dp` + `0.5dp` 语义描边）：成功（沉稳绿）、同步中（暖橙）、失败（朱砂红，整条可点立即重试）、仅本机（暖灰）。
- **底部控制区**：
  - 量程标题行（左「表盘最大量程」，右 `110 kg` `tnum`）+ `SmartisanSegmentedControl`（`100 kg | 110 kg | 200 kg`）。
  - 主操作按钮：锁定时为锤子蓝 `SmartisanButton("完成")`，未锁定时为纸质微凹次按钮 `SmartisanButton("收起")`。

### 5.3 称重记录页（`RecordsScreen.kt`）

- **顶栏**：`SmartisanTopBar(title = "称重记录")`，右侧动作位展示 `共 ${state.visibleRecordCount} 条`（`12.5sp tnum textSecondary`）。
- **筛选控制条**：页面左右 `14dp` 边距内放置 `SmartisanSegmentedControl`（`全部 | 上午 | 下午`，存在失败记录时自动扩展为第 4 项 `待确认 (${count})`）。
- **条件失败横幅**：有失败且不在「待确认」筛选时展示 `SyncAlertBanner`。
- **按日分组纸质卡片**：
  - 分组标题行：左 `MM月dd日 EEEE`（`12.5sp Medium textSecondary`，`tnum`）+ 若有相对标签（「今天」「昨天」），紧跟一枚 `20dp` 高圆角 `5dp` 锤子蓝淡染微标签。
  - 组内单行（`SmartisanRecordRow`，最小高 `62dp`，水平内边距 `14dp`，垂直 `12dp`）：
    - 左侧：**`34dp × 34dp` 圆角 `9dp` 昼夜印章托盘**（浅蓝底 `#EFF4FD` + `0.5dp #C7D9FA` 描边 + 「早」；浅橙底 `#FDF5EC` + `0.5dp #F0D2B2` 描边 + 「晚」；深色对应暗染底与描边），比纯圆更有锤子实体印章辨识度。
    - 中栏：上行 `HH:mm`（或 `MM月dd日 HH:mm`，`15sp Medium tnum`）+ 间距 `8dp` + 同步态文字（`11sp Medium`）；下行同段差值（`同段 +0.15 kg`，`12sp Regular tnum`）。
    - 右侧：仅当 `FAILED && canQuickRetry` 时展示朱砂红淡染小按钮「重试」；最右为 `SplitWeightReadout`（`20sp / 14sp / 12sp tnum`）。
  - 组内分割线：`SmartisanDivider(startIndent = 60.dp, endIndent = 14.dp)`，末项不画线。
- **4 种空态**：居中展示单行主提示（`15sp Medium`）+ 单行副提示（`12.5sp textSecondary`），无多余插画。

### 5.4 设置页（`SettingsScreen.kt`）

完全复用 `lineage24-settings-systemui-spec.md` 的锤子设置页秩序：
- **顶栏**：`SmartisanTopBar(title = "设置")`（移除右侧多余的「选项即时生效」文案，保持锤子式极简；各项操作即时生效本身已通过微反馈明确表达）。
- **分组 1 · 昼夜称重节律**（`SmartisanCard`）：
  - 顶部内嵌区：`PeriodTimelineBar` 升级为 `12dp` 高微凹刻度轨（圆角 `6dp`，`0.5dp` 外描边，上午段锤子蓝 `#3A6EE8`/`#5284F5`，下午段暖琥珀 `#D9822B`/`#EB9B47`，下方 `00:00`–`24:00` `10.5sp tnum` 刻度）+ 3 个等宽快捷预设芯片（`标准 00–12`、`早起 05–12`、`晚起 06–14`，圆角 `8dp`，选中态蓝染+描边，未选态微凹灰底）。
  - 发丝线 + `上午开始时间`（右显 `00:00` `15sp Medium tnum` 锤子蓝 + `16dp` 纤细右箭头）。
  - 发丝线 + `上午结束时间`（右显 `12:00` `15sp Medium tnum` 锤子蓝 + 纤细右箭头）。
  - 发丝线 + `下午时段（自动计算）`（右显暖橙微标签 `12:00 – 00:00` `tnum`）。
- **分组 2 · Webhook 自动同步**（`SmartisanCard`）：
  - `启用 Webhook 推送`：右侧使用 **`SmartisanSwitch`**。
  - 内嵌微凹 URL 输入框（`SmartisanTextField`：圆角 `9dp`，背景 `recessed`，常规 `0.5dp` 边框，聚焦态 `1.2dp` 锤子蓝边框，错误态 `1.2dp` 朱砂红边框）+ 内联错误/保存成功提示 + 仅在 `isEndpointDirty` 时平滑展开「还原（次按钮） / 保存地址（主按钮）」双按钮。
  - 契约说明小卡片：圆角 `8dp`、`recessed` 底、`0.5dp` 描边、`11sp` 等宽体（`FontFamily.Monospace`）展示 JSON 请求体与成功响应格式。
  - 发丝线 + `上午记录自动推送`（`SmartisanSwitch`）+ 发丝线 + `下午记录自动推送`（`SmartisanSwitch`）；当总开关关闭时此二项整体 `alpha = 0.45f`。
- **分组 3 · 设备与权限健康度**（`SmartisanCard`）：
  - 已绑定/未绑定体重秤行（右侧锤子蓝 `管理` / `绑定` + 纤细箭头）。
  - 发丝线 + `蓝牙发现与连接权限`（右侧纸质徽标：`已就绪` 沉稳绿 / `去授权` 暖橙）。
  - 发丝线 + `常驻守候与同步结果通知`（右侧纸质徽标：`已就绪` 沉稳绿 / `去开启` 暖橙）。
- **分组 4 · 关于与版本更新**（`SmartisanCard`）：
  - `检查应用更新`（摘要 `v${VERSION_NAME} (${VERSION_CODE}) · 源自 Gadgetbridge · AGPL-3.0`，右侧微凹版本徽标 `v${VERSION_NAME}` `tnum` + 箭头）。

### 5.5 弹窗与底部抽屉（`BottomSheets.kt`）

1. **统一抽屉壳（`SmartisanBottomSheet`）**：
   - **保留物理引擎**：完整保留现有单 `Animatable` 连续进度驱动的手指拖动/回弹/下滑关闭逻辑（零回弹闪屏）。
   - **视觉重塑**：距屏底与左右 `8dp`（含 `navigationBarsPadding()` + `imePadding()`），圆角 **`16dp`**（取代 `28dp`），表面 `card` + `0.5dp` `cardBorder` + `elevation = 12.dp`。
   - **经典顶栏**：顶部 `34dp × 3.5dp` 轻灰拉手 + 固定 `48dp` 标题区（`elevated` 底色，标题 `16sp Bold` 居中）+ 底部 **`0.5dp` 发丝分割线**，主体内容内边距 `16dp`。
2. **统一模态弹窗壳（`SmartisanModalDialog`）**：
   - 最大宽 `min(100vw - 32dp, 360dp)`，圆角 **`14dp`**，顶部 `52dp` `elevated` 顶栏（居中 `16sp Bold` 标题 + 底部 `0.5dp` 发丝线），内容区 `18dp` 内边距，底部双 `44dp` `SmartisanButton`。
3. **5 个业务弹窗要点**：
   - **`RecordDetailSheet`**：大号 `46sp tnum` 体重读数 + 昼夜标签；下方 `10dp` 圆角微凹信息卡（数据来源 / Webhook 状态 / 推送目标 / 服务端回执，行间 `0.5dp` 发丝线）；失败态附朱砂红防重复提示；底部「删除（朱砂红次按钮） / 重试或推送（锤子蓝主按钮） / 关闭（纸质次按钮）」；点击删除原地展开朱砂红淡染二次确认区（取消 / 朱砂红实心确认删除）。
   - **`DeviceControlSheet`**：顶部微凹设备状态卡（设备名 + 状态徽标 + 协议型号 + MAC 地址 `tnum` + 实时监听状态），下方 `SmartisanCard` 分组操作项（授权/开启蓝牙/恢复/刷新 + 更换体重秤 + 暂停后台监听），底部纸质次按钮「暂不连接，先看记录」。
   - **`ScaleScanSheet`**：顶部锤子蓝淡染唤醒提示条 + 扫描状态行（带克制 `16dp` 蓝环进度指示 + 非扫描态「重新扫描」微按钮）+ 候选设备纸质列表（或微凹空态面板）。
   - **`SmartisanTimePickerSheet`**：保留现有双 `NumberPicker` 滚轮（配 `tnum` 字体与上下 `0.5dp` 刻度选中框线），上方实时预览早晚区间（非法时朱砂红警示），下方「取消 / 确定生效」双实体按钮。
   - **`AppUpdateDialog`**：使用 `SmartisanModalDialog`，标题 `发现新版本 ${tagName}`，正文更新日志，底部「稍后 / 立即更新」。

---

## 6. 动效、物理阻尼与触感反馈参数表

严格对齐 `phase2-interactions-and-motion.md`：**高刚度、近临界阻尼（`0.85–0.95`）、干脆无果冻回弹**。

| 交互场景 | 驱动方式 | 参数（Compose `AnimationSpec`） | 视觉变化与触感 |
| :--- | :--- | :--- | :--- |
| **按钮 / 芯片按压** | `tween` + `spring` | 按下 `tween(90, FastOutSlowInEasing)`；松手 `spring(0.88f, 560f)` | `scale: 1.0 → 0.97 → 1.0`；底色微压暗 |
| **拟物开关拨动（`SmartisanSwitch`）** | `spring` | `spring(dampingRatio = 0.88f, stiffness = 600f)` | 滑块位移 + 轨色同步过渡 + 按压微拉宽 `27dp`；触感 `CLOCK_TICK` |
| **分段控件滑块（`SmartisanSegmentedControl`）** | `spring` | `spring(dampingRatio = 0.88f, stiffness = 500f)` | 白色实体滑块平移；触感 `CLOCK_TICK` |
| **底栏 Tab 切换** | `tween` + `spring` | 内容 `fadeIn(tween(160)) togetherWith fadeOut(tween(120))`；图标 `spring(0.86f, 560f)` | 干脆无拖尾；触感 `CLOCK_TICK` |
| **底部抽屉入场 / 回弹 / 退场** | `spring` / `tween` | 入场 `spring(0.88f, 420f)`；拖动回弹 `spring(0.86f, 500f)`；退场 `tween(190, FastOutSlowInEasing)` | 单 `Animatable` 连续联动遮罩与位移动画 |
| **模态弹窗入场 / 退场** | `tween` | 入场 `fadeIn(180) + scaleIn(200, initialScale = 0.94f)`；退场 `fadeOut(140) + scaleOut(150, targetScale = 0.95f)` | 克制微缩放 |
| **实时称重浮层入场 / 退场** | `tween` | 入场 `fadeIn(200) + slideInVertically(220) { it / 8 }`；退场 `fadeOut(160) + slideOutVertically(180) { it / 8 }` | 与表盘指针 `spring(0.86f, 260f)` 协同；锁定触发 `LONG_PRESS` |
| **趋势图点选 / 长按** | 瞬时 + 轻触感 | 准星线与外环直接响应 | 单击 `TextHandleMove`，长按 `LongPress` |
| **高危删除确认 / 校验失败** | 触感提示 | — | 校验失败或触发危险确认时配 `HapticFeedbackType.LongPress` / `REJECT` |
| **无障碍降级** | 系统 `ANIMATOR_DURATION_SCALE == 0` | 所有位移动画自动退化为瞬切，严禁阻塞抽屉关闭回调 | 状态机保持 100% 稳定 |

---

## 7. 工程落地文件映射（供 `@developer` 执行）

| 操作类型 | 文件路径 | 改动摘要 |
| :--- | :--- | :--- |
| **新增字体** | `app/src/main/res/font/smartisan_compact_{light,regular,medium,bold}.otf` | 从 `D:\SmartisanPort-Mi15\outputs\vendor_smartisan\fonts\` 引入核心字重 |
| **修改样式** | `app/src/main/res/values/styles.xml`、`values-night/styles.xml` | `windowBackground` / `colorBackground` 改为 `#F4F3F0` 与 `#121213` |
| **重构主题** | `ui/compose/theme/WeightTheme.kt` | 新增 `SmartisanColors`、`LocalSmartisanColors`、`SmartisanCompactFontFamily`，同步覆写 `MiuixTheme` 底层色板防残留组件串色 |
| **新增组件** | `ui/compose/components/SmartisanComponents.kt` | 实现 `SmartisanTopBar`、`SmartisanBottomBar`、`SmartisanCard`、`SmartisanDivider`、`SmartisanSwitch`、`SmartisanSegmentedControl`、`SmartisanButton`、`SmartisanMicroPill`、`SmartisanTag`、`SmartisanPreferenceRow`、`SmartisanTextField` |
| **重构组件** | `ui/compose/components/WeightIcons.kt`、`CommonComponents.kt`、`WeightChartCanvas.kt`、`WeightGaugeCanvas.kt`、`BottomSheets.kt` | 全面切换为 Smartisan 拟物视觉、字体与 `tnum` 刻度；保留 `NumberPicker` 滚轮与连续拖拽引擎 |
| **重构页面** | `ui/compose/WeightTrackerApp.kt`、`screens/OverviewScreen.kt`、`RecordsScreen.kt`、`SettingsScreen.kt`、`LiveWeighingOverlay.kt` | 应用新顶栏/底栏/卡片/拟物开关/精密秤盘，保持全部 `WeightAppController` 回调与状态绑定不变 |
| **绝对禁止修改** | `domain/*`、`data/*`、`sync/*`、`ble/*`、`ScaleService.java`、`WebhookWorker.java`、`MainActivity.kt`（BLE 逻辑）、`app/src/test/**` | 保证 BLE 连接、DB v2、Webhook 契约与现有单测零回归 |

---

## 8. 逐屏验收截图清单与视觉签收门禁（供 `@developer` & `@evaluator`）

改版编译完成后，须在真机或模拟器采集 **浅色 + 深色双套截图**，按以下点位逐屏核对：

| 点位 ID | 必采截图文件名（浅 / 深） | 验收场景 | 核心核对项（P0/P1） |
| :--- | :--- | :--- | :--- |
| **WT-01** | `wt-01-overview-light.png` / `wt-01-overview-dark.png` | **概览页（有数据常规态）** | 暖白 `#F4F3F0` / 炭黑 `#121213` 底板；居中 `56dp` 顶栏；`12dp` 卡片外描边与轻阴影清晰；BLE 状态条 3 段排布清晰；大字读数 `tnum` 与昼夜双曲线对比度达标；底部 3 栏无 Material 胶囊底框 |
| **WT-02** | `wt-02-overview-empty-light.png` / `wt-02-overview-empty-dark.png` | **概览页（未绑秤首次空态）** | 拟物秤托盘 + 三步微凹指引卡 + 锤子蓝主按钮对齐整洁，无裁切或冗余文案 |
| **WT-03** | `wt-03-overview-selected.png` | **趋势图点选快照态 + 单看昼夜曲线** | 准星线、选中高亮环、顶部「详情 / 返回最新」小胶囊、单看昼夜摘要卡高亮框均正常 |
| **WT-04** | `wt-04-records-light.png` / `wt-04-records-dark.png` | **称重记录页** | 居中顶栏 + `共 N 条`；微凹分段筛选条；早/晚圆角印章 + `0.5dp` 缩进发丝线 + `tnum` 对齐 |
| **WT-05** | `wt-05-settings-light.png` / `wt-05-settings-dark.png` | **设置页（含滚屏下半段）** | 4 组实体纸质卡片；**`SmartisanSwitch` 物理凹槽 + 纯白圆钮无对勾**；24h 微凹刻度条与 3 预设芯片；微凹 Webhook 输入框与内联提示 |
| **WT-06** | `wt-06-live-weighing-light.png` / `wt-06-live-weighing-dark.png` | **实时称重全屏秤盘台（锁定态）** | 机械刻度外槽、分度线、`Smartisan_Compact` `tnum` 刻度与中心大读数、游标指针不遮字、同段差值与回执条清晰 |
| **WT-07** | `wt-07-sheets-device-scan.png` | **设备控制抽屉 / 扫描抽屉** | `16dp` 圆角 + `48dp` 经典顶栏与 `0.5dp` 发丝线；6 态状态卡与分组操作项清晰无截断 |
| **WT-08** | `wt-08-sheets-detail-timepicker.png` | **记录详情抽屉（含删除确认）/ 时间选择滚轮** | 详情大读数与信息卡层次清晰；朱砂红二次确认区醒目；时间滚轮与预览文字 `tnum` 无遮挡 |

### 视觉签收硬门禁（放行条件：**P0 = 0，P1 = 0**）
1. **[P0 零容忍]** 编译通过（`assembleDebug` / `testDebugUnitTest` 全绿）；启动、切 Tab、开合全部 5 个抽屉/弹窗、进入实时称重台零崩溃/零 ANR；BLE 权限、扫描、绑定、实时读数、Webhook 逻辑零回归。
2. **[P1 色彩与材质]** 全屏严格命中暖白 `#F4F3F0` / 炭黑 `#121213` 双色体系，无 Material You 串色、无冷蓝灰底残留、无浅底白字或暗底黑字对比度不足（所有文本 ≥ WCAG AA `4.5:1`）。
3. **[P1 拟物核心件]** 设置页开关必须为物理凹槽纯白圆钮（无对勾、无膨胀）；分组卡片具备 `12dp` 圆角 + `0.5dp` 外描边 + 缩进发丝线；顶栏固定 `56dp` 且标题水平居中；分段控件为微凹滑槽态。
4. **[P1 排印与安全区]** `Smartisan_Compact` 字体实际生效且所有体重/日期/刻度开启 `tnum`；状态栏挖孔区与底部手势导航条零重叠、零遮挡；冷启动无闪白/闪黑。
