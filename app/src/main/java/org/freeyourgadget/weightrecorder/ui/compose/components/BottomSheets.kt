/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.freeyourgadget.weightrecorder.ble.ScaleScanner
import org.freeyourgadget.weightrecorder.domain.RecordState
import org.freeyourgadget.weightrecorder.domain.WeighingPeriods
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.sync.AppUpdateManager
import org.freeyourgadget.weightrecorder.ui.compose.RecordItemUi
import org.freeyourgadget.weightrecorder.ui.compose.ScaleLinkState
import org.freeyourgadget.weightrecorder.ui.compose.TimePickerTarget
import org.freeyourgadget.weightrecorder.ui.compose.theme.LocalWeightAccents
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.net.URI
import java.util.Locale

/**
 * Crash-free, physics-continuous HyperOS bottom sheet container.
 * Uses a single continuous Animatable progress (0f = offscreen, 1f = fully open) for both
 * interactive finger dragging and enter/exit transitions, eliminating any snap-back flash on dismiss.
 */
@Composable
private fun HyperBottomSheet(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var isRendered by remember { mutableStateOf(show) }
    var sheetHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(show) {
        if (show) {
            isRendered = true
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
            )
        } else if (isRendered) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            )
            isRendered = false
        }
    }

    if (!show && !isRendered) return

    BackHandler(enabled = show, onBack = onDismissRequest)

    Box(modifier = Modifier.fillMaxSize()) {
        // Scrim tracks sheet progress continuously during drag, enter, and exit
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.46f))
                .clickable(
                    enabled = show,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                ),
        )

        // Outer wrapper includes navigation bar & bottom margin so translationY = size.height moves 100% offscreen
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { sheetHeightPx = it.height }
                .graphicsLayer {
                    translationY = (1f - progress.value.coerceIn(0f, 1f)) * size.height
                }
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surfaceContainer)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .pointerInput(show) {
                        if (!show) return@pointerInput
                        val velocityTracker = VelocityTracker()
                        val minDismissPx = 104.dp.toPx()
                        val minFlickDisplacementPx = 20.dp.toPx()
                        val flickVelocityPx = 650.dp.toPx()

                        detectVerticalDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val h = sheetHeightPx.coerceAtLeast(1).toFloat()
                                val next = (progress.value - dragAmount / h).coerceIn(0f, 1f)
                                scope.launch { progress.snapTo(next) }
                            },
                            onDragEnd = {
                                val h = sheetHeightPx.coerceAtLeast(1).toFloat()
                                val draggedDownPx = (1f - progress.value) * h
                                val vy = velocityTracker.calculateVelocity().y
                                val thresholdPx = minOf(minDismissPx, h * 0.25f)
                                val shouldDismiss = draggedDownPx >= thresholdPx ||
                                    (vy >= flickVelocityPx && draggedDownPx >= minFlickDisplacementPx)

                                if (shouldDismiss) {
                                    // Keep current progress.value untouched; LaunchedEffect(show=false) glides straight to 0f!
                                    onDismissRequest()
                                } else {
                                    scope.launch {
                                        progress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 500f),
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    progress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(dampingRatio = 0.84f, stiffness = 500f),
                                    )
                                }
                            },
                        )
                    }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 4.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.dividerLine),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(16.dp))
                content()
            }
        }
    }
}

@Composable
private fun HyperModalDialog(
    show: Boolean,
    title: String,
    summary: String?,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = MiuixTheme.colorScheme

    BackHandler(enabled = show, onBack = onDismissRequest)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = show,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest,
                    ),
            )
        }

        AnimatedVisibility(
            visible = show,
            enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.94f),
            exit = fadeOut(tween(140)) + scaleOut(tween(150), targetScale = 0.95f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(colors.surfaceContainer)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(22.dp),
            ) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                if (!summary.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = summary,
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                Spacer(Modifier.height(20.dp))
                content()
            }
        }
    }
}

@Composable
fun RecordDetailSheet(
    record: WeightRecord?,
    recordItem: RecordItemUi?,
    periods: WeighingPeriods,
    canManualSend: Boolean,
    onDismiss: () -> Unit,
    onRetrySend: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current
    var lastRecord by remember { mutableStateOf(record) }
    var lastItem by remember { mutableStateOf(recordItem) }
    LaunchedEffect(record, recordItem) {
        if (record != null) {
            lastRecord = record
            lastItem = recordItem
        }
    }
    var confirmDelete by remember(record?.id) { mutableStateOf(false) }

    HyperBottomSheet(
        show = record != null,
        title = "称重记录详情",
        onDismissRequest = onDismiss,
    ) {
        val activeRecord = record ?: lastRecord ?: return@HyperBottomSheet
        val activeItem = if (record != null) recordItem else lastItem
        val morning = periods.isMorning(activeRecord.timeMillis)
        val state = activeRecord.parsedState()
        val formattedWeight = String.format(Locale.US, "%.2f", activeRecord.weight)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SplitWeightReadout(
                    formattedWeight = formattedWeight,
                    mainSize = 48.sp,
                    unitSize = 16.sp,
                )
                MiuixPillTag(
                    text = if (morning) "● 上午时段" else "◆ 下午时段",
                    containerColor = if (morning) accents.morningContainer else accents.afternoonContainer,
                    contentColor = if (morning) accents.onMorningContainer else accents.onAfternoonContainer,
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiuixPillTag(
                    text = formatDate(activeRecord.timeMillis, "yyyy.MM.dd EEEE HH:mm"),
                    containerColor = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer,
                )
                activeItem?.deltaFromPrevSamePeriod?.let { delta ->
                    MiuixPillTag(
                        text = "较前次同段 ${formatSignedDelta(delta)}",
                        containerColor = colors.secondaryContainer,
                        contentColor = colors.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Source & Sync receipt card
            val statusBg = when (state) {
                RecordState.SUCCESS -> accents.successContainer
                RecordState.FAILED -> accents.dangerContainer
                RecordState.PENDING, RecordState.SENDING -> accents.warningContainer
                RecordState.LOCAL -> accents.subtleSurface
            }
            val statusFg = when (state) {
                RecordState.SUCCESS -> accents.onSuccessContainer
                RecordState.FAILED -> accents.danger
                RecordState.PENDING, RecordState.SENDING -> accents.onWarningContainer
                RecordState.LOCAL -> colors.onSurfaceVariantSummary
            }
            val endpointHost = remember(activeRecord.endpoint) {
                runCatching { URI(activeRecord.endpoint).host }.getOrNull().orEmpty()
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(accents.subtleSurface)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "数据来源",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Text(
                        text = when (activeRecord.source) {
                            "history" -> "体重秤离线历史导入"
                            "screenshot-restore" -> "历史恢复记录"
                            else -> "蓝牙实时称重锁定"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Webhook 状态",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                    MiuixPillTag(
                        text = state.label,
                        containerColor = statusBg,
                        contentColor = statusFg,
                    )
                }

                if (endpointHost.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "推送目标",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                        Text(
                            text = endpointHost,
                            fontSize = 12.sp,
                            color = colors.onSurface,
                        )
                    }
                }

                if (activeRecord.message.isNotEmpty() && !activeRecord.isScreenshotRestore) {
                    HorizontalDivider()
                    Text(
                        text = activeRecord.message,
                        style = MiuixTheme.textStyles.body2,
                        color = if (state == RecordState.FAILED) accents.danger else colors.onSurface,
                    )
                }
            }

            if (state == RecordState.FAILED) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "提示：若因网络超时未收到回执，服务端可能已入库。建议确认后再点击重试，避免重复记录。",
                    fontSize = 12.sp,
                    color = accents.danger,
                )
            }

            Spacer(Modifier.height(20.dp))
            if (confirmDelete) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(accents.dangerContainer)
                        .padding(14.dp),
                ) {
                    Text(
                        text = "永久删除这条 $formattedWeight kg 的记录？",
                        fontSize = 14.sp,
                        color = accents.danger,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "删除仅移除本机记录，不会撤回已发送的 Webhook 数据。",
                        fontSize = 12.sp,
                        color = accents.onDangerContainer,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TextButton(
                            text = "取消",
                            onClick = { confirmDelete = false },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "确认删除",
                            onClick = onDelete,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColors(
                                color = accents.danger,
                                textColor = colors.onPrimary,
                            ),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        text = "删除",
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(
                            color = accents.dangerContainer,
                            textColor = accents.danger,
                        ),
                        modifier = Modifier.weight(0.9f),
                    )
                    if (canManualSend) {
                        TextButton(
                            text = if (state == RecordState.FAILED) "立即重试同步" else "手动推送 Webhook",
                            onClick = onRetrySend,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                    TextButton(
                        text = "关闭",
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }
        }
    }
}

@Composable
fun DeviceControlSheet(
    show: Boolean,
    deviceName: String,
    deviceAddress: String,
    deviceTypeLabel: String,
    deviceModel: String,
    deviceStatus: String,
    linkState: ScaleLinkState,
    onPrimaryLinkAction: () -> Unit,
    onRefreshLink: () -> Unit,
    onResumeTracking: () -> Unit,
    onPauseTracking: () -> Unit,
    onSwitchDevice: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current

    HyperBottomSheet(
        show = show,
        title = if (linkState == ScaleLinkState.CONNECTED) "体重秤已连接" else "连接体重秤",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(accents.subtleSurface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = deviceName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    val (tagText, tagBg, tagFg) = when (linkState) {
                        ScaleLinkState.CONNECTED -> Triple("已连接", accents.successContainer, accents.onSuccessContainer)
                        ScaleLinkState.LISTENING -> Triple("等待唤醒连接", accents.morningContainer, accents.onMorningContainer)
                        ScaleLinkState.PAUSED -> Triple("已暂停", colors.secondaryContainer, colors.onSurfaceVariantSummary)
                        ScaleLinkState.BLUETOOTH_OFF -> Triple("蓝牙未开", accents.warningContainer, accents.onWarningContainer)
                        ScaleLinkState.PERMISSION_MISSING -> Triple("缺少权限", accents.warningContainer, accents.onWarningContainer)
                        ScaleLinkState.UNBOUND -> Triple("未绑定", colors.secondaryContainer, colors.onSurfaceVariantSummary)
                    }
                    MiuixPillTag(text = tagText, containerColor = tagBg, contentColor = tagFg)
                }

                if (deviceTypeLabel.isNotEmpty()) {
                    Text(
                        text = "识别协议：$deviceTypeLabel" +
                            if (deviceModel.isNotEmpty()) " · 型号 $deviceModel" else "",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                if (deviceAddress.isNotEmpty()) {
                    Text(
                        text = "蓝牙地址：$deviceAddress",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (linkState == ScaleLinkState.LISTENING) {
                        InfiniteProgressIndicator(modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = when (linkState) {
                            ScaleLinkState.LISTENING -> "正在监听蓝牙广播 · 请轻踩体重秤唤醒连接"
                            ScaleLinkState.BLUETOOTH_OFF -> "手机蓝牙当前已关闭，开启后即可自动连接"
                            ScaleLinkState.PERMISSION_MISSING -> "尚未授予蓝牙权限，授权后即可自动连接"
                            ScaleLinkState.PAUSED -> "后台监听已暂停，开启后上秤自动连接"
                            else -> "当前状态：$deviceStatus"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    when (linkState) {
                        ScaleLinkState.PERMISSION_MISSING -> {
                            ArrowPreference(
                                title = "授权蓝牙发现与连接权限",
                                summary = "允许应用连接已绑定的蓝牙体重秤",
                                onClick = {
                                    onDismiss()
                                    onPrimaryLinkAction()
                                },
                                endActions = {
                                    Text("去授权", fontSize = 13.sp, color = colors.primary, fontWeight = FontWeight.Medium)
                                },
                            )
                        }
                        ScaleLinkState.BLUETOOTH_OFF -> {
                            ArrowPreference(
                                title = "开启系统蓝牙并重连",
                                summary = "打开蓝牙后将自动恢复低延迟扫描连接",
                                onClick = {
                                    onDismiss()
                                    onPrimaryLinkAction()
                                },
                                endActions = {
                                    Text("去开启", fontSize = 13.sp, color = colors.primary, fontWeight = FontWeight.Medium)
                                },
                            )
                        }
                        ScaleLinkState.PAUSED -> {
                            ArrowPreference(
                                title = "恢复后台上秤监听",
                                summary = "开启后踩秤自动唤醒并保存体重",
                                onClick = {
                                    onDismiss()
                                    onResumeTracking()
                                },
                                endActions = {
                                    Text("开启", fontSize = 13.sp, color = colors.primary, fontWeight = FontWeight.Medium)
                                },
                            )
                        }
                        else -> {
                            ArrowPreference(
                                title = "立即刷新蓝牙连接",
                                summary = "主动检测连接活性并重新发起低延迟唤醒扫描",
                                onClick = {
                                    onRefreshLink()
                                },
                                endActions = {
                                    Text("刷新", fontSize = 13.sp, color = colors.primary, fontWeight = FontWeight.Medium)
                                },
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    ArrowPreference(
                        title = "重新扫描 / 更换体重秤",
                        summary = "搜索附近其他支持的小米或标准蓝牙秤",
                        onClick = {
                            onDismiss()
                            onSwitchDevice()
                        },
                    )

                    if (linkState == ScaleLinkState.LISTENING || linkState == ScaleLinkState.CONNECTED) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ArrowPreference(
                            title = "暂停后台监听",
                            summary = "停止常驻通知与蓝牙自动连接",
                            onClick = {
                                onDismiss()
                                onPauseTracking()
                            },
                            endActions = {
                                Text("暂停", fontSize = 13.sp, color = accents.danger, fontWeight = FontWeight.Medium)
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            TextButton(
                text = "暂不连接，先看记录",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 46.dp,
            )
        }
    }
}

@Composable
fun ScaleScanSheet(
    show: Boolean,
    candidates: List<ScaleScanner.Candidate>,
    status: String,
    isScanning: Boolean,
    onSelect: (ScaleScanner.Candidate) -> Unit,
    onRescan: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current

    HyperBottomSheet(
        show = show,
        title = "搜索并绑定体重秤",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        ) {
            // Wake-up guide banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accents.morningContainer)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accents.morning),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "请轻踩一下体重秤，待秤面数字亮起后即可被发现",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = accents.onMorningContainer,
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isScanning) {
                    InfiniteProgressIndicator(modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = status,
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.weight(1f),
                )
                if (!isScanning) {
                    TextButton(
                        text = "重新扫描",
                        onClick = onRescan,
                        minWidth = 76.dp,
                        minHeight = 34.dp,
                        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            if (candidates.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accents.subtleSurface),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = if (isScanning) "正在监听附近蓝牙广播…" else "暂未发现支持的体重秤",
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "支持小米体重秤 / 体脂秤 (MIBFS·MIBCS) / 标准蓝牙秤",
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            } else {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        candidates.forEachIndexed { idx, candidate ->
                            ArrowPreference(
                                title = candidate.name,
                                summary = "${candidate.kind.label} · ${candidate.address}",
                                onClick = { onSelect(candidate) },
                                endActions = {
                                    MiuixPillTag(
                                        text = "绑定连接",
                                        containerColor = accents.morningContainer,
                                        contentColor = accents.onMorningContainer,
                                    )
                                },
                            )
                            if (idx < candidates.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Native Miuix wheel time picker sheet replacing legacy Android XML TimePickerDialog.
 */
@Composable
fun MiuixTimePickerSheet(
    target: TimePickerTarget?,
    morningStart: Int,
    morningEnd: Int,
    onConfirm: (newStart: Int, newEnd: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current
    var lastTarget by remember { mutableStateOf(target) }
    LaunchedEffect(target) {
        if (target != null) lastTarget = target
    }
    val activeTarget = target ?: lastTarget
    val initialMinutes = if (activeTarget == TimePickerTarget.MORNING_END) morningEnd else morningStart

    var selectedHour by remember(activeTarget, initialMinutes) { mutableIntStateOf(initialMinutes / 60) }
    var selectedMinute by remember(activeTarget, initialMinutes) { mutableIntStateOf(initialMinutes % 60) }

    val candidateMinutes = selectedHour * 60 + selectedMinute
    val previewStart = if (activeTarget == TimePickerTarget.MORNING_START) candidateMinutes else morningStart
    val previewEnd = if (activeTarget == TimePickerTarget.MORNING_END) candidateMinutes else morningEnd
    val isValid = previewStart != previewEnd

    HyperBottomSheet(
        show = target != null,
        title = if (activeTarget == TimePickerTarget.MORNING_END) "选择上午结束时间" else "选择上午开始时间",
        onDismissRequest = onDismiss,
    ) {
        if (activeTarget == null) return@HyperBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (isValid) {
                    "上午：${WeighingPeriods(previewStart, previewEnd).morningRange()}  ·  下午：${WeighingPeriods(previewStart, previewEnd).afternoonRange()}"
                } else {
                    "开始时间与结束时间不能相同"
                },
                fontSize = 12.sp,
                color = if (isValid) colors.onSurfaceVariantSummary else accents.danger,
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                NumberPicker(
                    value = selectedHour,
                    onValueChange = { selectedHour = it },
                    range = 0..23,
                    label = { String.format(Locale.US, "%02d 时", it) },
                    wrapAround = true,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = ":",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                NumberPicker(
                    value = selectedMinute,
                    onValueChange = { selectedMinute = it },
                    range = 0..59,
                    label = { String.format(Locale.US, "%02d 分", it) },
                    wrapAround = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "确定生效",
                    onClick = {
                        if (isValid) {
                            onConfirm(previewStart, previewEnd)
                        }
                    },
                    enabled = isValid,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    updateInfo: AppUpdateManager.UpdateInfo?,
    onConfirm: (AppUpdateManager.UpdateInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    var lastInfo by remember { mutableStateOf(updateInfo) }
    LaunchedEffect(updateInfo) {
        if (updateInfo != null) lastInfo = updateInfo
    }
    val activeInfo = updateInfo ?: lastInfo

    HyperModalDialog(
        show = updateInfo != null,
        title = activeInfo?.let { "发现新版本 ${it.tagName}" } ?: "版本更新",
        summary = activeInfo?.body?.ifBlank { "下载完成后将自动拉起系统安装，本机记录与设置完整保留。" },
        onDismissRequest = onDismiss,
    ) {
        val info = activeInfo ?: return@HyperModalDialog
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "稍后",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "立即更新",
                onClick = { onConfirm(info) },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
