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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.freeyourgadget.weightrecorder.ble.ScaleScanner
import org.freeyourgadget.weightrecorder.domain.RecordState
import org.freeyourgadget.weightrecorder.domain.WeighingPeriods
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.sync.AppUpdateManager
import org.freeyourgadget.weightrecorder.ui.compose.RecordItemUi
import org.freeyourgadget.weightrecorder.ui.compose.ScaleLinkState
import org.freeyourgadget.weightrecorder.ui.compose.TimePickerTarget
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanTheme
import java.net.URI
import java.util.Locale

@Composable
private fun SmartisanBottomSheet(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = SmartisanTheme.colors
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(colors.scrim)
                .clickable(
                    enabled = show,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                ),
        )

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
            val shape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = colors.contactShadow,
                        spotColor = colors.contactShadow,
                    )
                    .clip(shape)
                    .background(colors.card)
                    .border(0.5.dp, colors.cardBorder, shape)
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
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(colors.barGradientTop, colors.barGradientBottom),
                            )
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(colors.cardBorder),
                    )
                    Spacer(Modifier.height(6.dp))
                    SmartisanText(
                        text = title,
                        style = SmartisanTheme.typography.sheetTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                }
                SmartisanDivider(startIndent = 0.dp, endIndent = 0.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SmartisanModalDialog(
    show: Boolean,
    title: String,
    summary: String?,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = SmartisanTheme.colors

    BackHandler(enabled = show, onBack = onDismissRequest)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = show,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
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
            val shape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .widthIn(max = 360.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = colors.contactShadow,
                        spotColor = colors.contactShadow,
                    )
                    .clip(shape)
                    .background(colors.card)
                    .border(0.5.dp, colors.cardBorder, shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(colors.barGradientTop, colors.barGradientBottom),
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SmartisanText(
                        text = title,
                        style = SmartisanTheme.typography.sheetTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                }
                SmartisanDivider(startIndent = 0.dp, endIndent = 0.dp)

                Column(modifier = Modifier.padding(18.dp)) {
                    if (!summary.isNullOrBlank()) {
                        SmartisanText(
                            text = summary,
                            style = SmartisanTheme.typography.rowSubtitle,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(18.dp))
                    }
                    content()
                }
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
    val colors = SmartisanTheme.colors
    var lastRecord by remember { mutableStateOf(record) }
    var lastItem by remember { mutableStateOf(recordItem) }
    LaunchedEffect(record, recordItem) {
        if (record != null) {
            lastRecord = record
            lastItem = recordItem
        }
    }
    var confirmDelete by remember(record?.id) { mutableStateOf(false) }

    SmartisanBottomSheet(
        show = record != null,
        title = "称重记录详情",
        onDismissRequest = onDismiss,
    ) {
        val activeRecord = record ?: lastRecord ?: return@SmartisanBottomSheet
        val activeItem = if (record != null) recordItem else lastItem
        val morning = periods.isMorning(activeRecord.timeMillis)
        val state = activeRecord.parsedState()
        val formattedWeight = String.format(Locale.US, "%.2f", activeRecord.weight)

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SplitWeightReadout(
                    formattedWeight = formattedWeight,
                    mainSize = 46.sp,
                    unitSize = 16.sp,
                )
                SmartisanTag(
                    text = if (morning) "上午时段" else "下午时段",
                    containerColor = Color.Transparent,
                    contentColor = colors.textSecondary,
                    borderColor = colors.cardBorder,
                )
            }
            Spacer(Modifier.height(8.dp))

            val metaLine = buildString {
                append(formatDate(activeRecord.timeMillis, "yyyy.MM.dd EEEE HH:mm"))
                activeItem?.deltaFromPrevSamePeriod?.let { delta ->
                    append("  ·  较前次同段 ")
                    append(formatSignedDelta(delta))
                }
            }
            SmartisanText(
                text = metaLine,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum",
                color = colors.textSecondary,
            )

            Spacer(Modifier.height(14.dp))

            val statusFg = when (state) {
                RecordState.FAILED -> colors.accentHammerRed
                else -> colors.textPrimary
            }
            val endpointHost = remember(activeRecord.endpoint) {
                runCatching { URI(activeRecord.endpoint).host }.getOrNull().orEmpty()
            }

            val metaShape = RoundedCornerShape(10.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(metaShape)
                    .background(colors.recessedSubtle)
                    .border(0.5.dp, colors.cardBorder, metaShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmartisanText("数据来源", fontSize = 12.sp, color = colors.textSecondary)
                    SmartisanText(
                        text = when (activeRecord.source) {
                            "history" -> "体重秤离线历史导入"
                            "screenshot-restore" -> "历史恢复记录"
                            else -> "蓝牙实时称重锁定"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmartisanText("Webhook 状态", fontSize = 12.sp, color = colors.textSecondary)
                    SmartisanText(
                        text = state.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusFg,
                    )
                }

                if (endpointHost.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SmartisanText("推送目标", fontSize = 12.sp, color = colors.textSecondary)
                        SmartisanText(endpointHost, fontSize = 12.sp, color = colors.textPrimary)
                    }
                }

                val trimmedMsg = activeRecord.message.trim()
                val showMessage = trimmedMsg.isNotEmpty() &&
                    !activeRecord.isScreenshotRestore &&
                    !(state == RecordState.SUCCESS && trimmedMsg.equals("OK", ignoreCase = true))
                if (showMessage) {
                    SmartisanDivider(startIndent = 0.dp, endIndent = 0.dp)
                    SmartisanText(
                        text = trimmedMsg,
                        fontSize = 12.5.sp,
                        color = if (state == RecordState.FAILED) colors.accentHammerRed else colors.textSecondary,
                    )
                }
            }

            if (state == RecordState.FAILED) {
                Spacer(Modifier.height(8.dp))
                SmartisanText(
                    text = "提示：若因网络超时未收到回执，服务端可能已入库。建议确认后再点击重试，避免重复记录。",
                    fontSize = 12.sp,
                    color = colors.accentHammerRed,
                )
            }

            Spacer(Modifier.height(18.dp))
            if (confirmDelete) {
                val warnShape = RoundedCornerShape(10.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(warnShape)
                        .background(colors.accentHammerRedContainer)
                        .border(0.5.dp, colors.accentHammerRed.copy(alpha = 0.40f), warnShape)
                        .padding(14.dp),
                ) {
                    SmartisanText(
                        text = "永久删除这条 $formattedWeight kg 的记录？",
                        fontSize = 14.sp,
                        color = colors.accentHammerRed,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    )
                    Spacer(Modifier.height(4.dp))
                    SmartisanText(
                        text = "删除仅移除本机记录，不会撤回已发送的 Webhook 数据。",
                        fontSize = 12.sp,
                        color = colors.onAccentHammerRedContainer,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SmartisanButton(
                            text = "取消",
                            onClick = { confirmDelete = false },
                            style = SmartisanButtonStyle.Secondary,
                            height = 42.dp,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )
                        SmartisanButton(
                            text = "确认删除",
                            onClick = onDelete,
                            style = SmartisanButtonStyle.Danger,
                            height = 42.dp,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmartisanButton(
                        text = "删除",
                        onClick = { confirmDelete = true },
                        style = SmartisanButtonStyle.DangerSubtle,
                        height = 44.dp,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(0.85f),
                    )
                    if (canManualSend) {
                        SmartisanButton(
                            text = if (state == RecordState.FAILED) "立即重试同步" else "手动推送",
                            onClick = onRetrySend,
                            style = SmartisanButtonStyle.Primary,
                            height = 44.dp,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1.35f),
                        )
                    }
                    SmartisanButton(
                        text = "关闭",
                        onClick = onDismiss,
                        style = SmartisanButtonStyle.Secondary,
                        height = 44.dp,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(0.85f),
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
    val colors = SmartisanTheme.colors

    SmartisanBottomSheet(
        show = show,
        title = if (linkState == ScaleLinkState.CONNECTED) "体重秤已连接" else "连接体重秤",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val infoShape = RoundedCornerShape(10.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(infoShape)
                    .background(colors.recessedSubtle)
                    .border(0.5.dp, colors.cardBorder, infoShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val ledColor = when (linkState) {
                            ScaleLinkState.CONNECTED, ScaleLinkState.LISTENING -> colors.accentPrimary
                            ScaleLinkState.BLUETOOTH_OFF, ScaleLinkState.PERMISSION_MISSING -> colors.accentHammerRed
                            else -> colors.textTertiary
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ledColor),
                        )
                        Spacer(Modifier.width(8.dp))
                        SmartisanText(
                            text = deviceName,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary,
                        )
                    }
                    val (tagText, tagFg) = when (linkState) {
                        ScaleLinkState.CONNECTED -> "已连接" to colors.accentPrimary
                        ScaleLinkState.LISTENING -> "等待唤醒" to colors.accentPrimary
                        ScaleLinkState.PAUSED -> "已暂停" to colors.textSecondary
                        ScaleLinkState.BLUETOOTH_OFF -> "蓝牙未开" to colors.accentHammerRed
                        ScaleLinkState.PERMISSION_MISSING -> "缺少权限" to colors.accentHammerRed
                        ScaleLinkState.UNBOUND -> "未绑定" to colors.textSecondary
                    }
                    SmartisanTag(
                        text = tagText,
                        containerColor = Color.Transparent,
                        contentColor = tagFg,
                        borderColor = colors.cardBorder,
                    )
                }

                if (deviceTypeLabel.isNotEmpty()) {
                    SmartisanText(
                        text = "识别协议：$deviceTypeLabel" +
                            if (deviceModel.isNotEmpty()) " · 型号 $deviceModel" else "",
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                    )
                }
                if (deviceAddress.isNotEmpty()) {
                    SmartisanText(
                        text = "蓝牙地址：$deviceAddress",
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                        color = colors.textSecondary,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (linkState == ScaleLinkState.LISTENING) {
                        SmartisanSpinner(modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    SmartisanText(
                        text = when (linkState) {
                            ScaleLinkState.LISTENING -> "正在监听蓝牙广播 · 请轻踩体重秤唤醒连接"
                            ScaleLinkState.BLUETOOTH_OFF -> "手机蓝牙当前已关闭，开启后即可自动连接"
                            ScaleLinkState.PERMISSION_MISSING -> "尚未授予蓝牙权限，授权后即可自动连接"
                            ScaleLinkState.PAUSED -> "后台监听已暂停，开启后上秤自动连接"
                            else -> "当前状态：$deviceStatus"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            SmartisanCard(modifier = Modifier.fillMaxWidth()) {
                when (linkState) {
                    ScaleLinkState.PERMISSION_MISSING -> {
                        SmartisanSettingRow(
                            title = "授权蓝牙发现与连接权限",
                            summary = "允许应用连接已绑定的蓝牙体重秤",
                            onClick = {
                                onDismiss()
                                onPrimaryLinkAction()
                            },
                            endContent = {
                                SmartisanText("去授权", fontSize = 13.sp, color = colors.accentPrimary, fontWeight = FontWeight.Medium)
                            },
                        )
                    }
                    ScaleLinkState.BLUETOOTH_OFF -> {
                        SmartisanSettingRow(
                            title = "开启系统蓝牙并重连",
                            summary = "打开蓝牙后将自动恢复低延迟扫描连接",
                            onClick = {
                                onDismiss()
                                onPrimaryLinkAction()
                            },
                            endContent = {
                                SmartisanText("去开启", fontSize = 13.sp, color = colors.accentPrimary, fontWeight = FontWeight.Medium)
                            },
                        )
                    }
                    ScaleLinkState.PAUSED -> {
                        SmartisanSettingRow(
                            title = "恢复后台上秤监听",
                            summary = "开启后踩秤自动唤醒并保存体重",
                            onClick = {
                                onDismiss()
                                onResumeTracking()
                            },
                            endContent = {
                                SmartisanText("开启", fontSize = 13.sp, color = colors.accentPrimary, fontWeight = FontWeight.Medium)
                            },
                        )
                    }
                    else -> {
                        SmartisanSettingRow(
                            title = "立即刷新蓝牙连接",
                            summary = "主动检测连接活性并重新发起低延迟唤醒扫描",
                            onClick = onRefreshLink,
                            endContent = {
                                SmartisanText("刷新", fontSize = 13.sp, color = colors.accentPrimary, fontWeight = FontWeight.Medium)
                            },
                        )
                    }
                }

                SmartisanDivider()

                SmartisanSettingRow(
                    title = "重新扫描 / 更换体重秤",
                    summary = "搜索附近其他支持的小米或标准蓝牙秤",
                    onClick = {
                        onDismiss()
                        onSwitchDevice()
                    },
                )

                if (linkState == ScaleLinkState.LISTENING || linkState == ScaleLinkState.CONNECTED) {
                    SmartisanDivider()
                    SmartisanSettingRow(
                        title = "暂停后台监听",
                        summary = "停止常驻通知与蓝牙自动连接",
                        onClick = {
                            onDismiss()
                            onPauseTracking()
                        },
                        endContent = {
                            SmartisanText("暂停", fontSize = 13.sp, color = colors.accentHammerRed, fontWeight = FontWeight.Medium)
                        },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            SmartisanButton(
                text = "暂不连接，先看记录",
                onClick = onDismiss,
                style = SmartisanButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp,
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
    val colors = SmartisanTheme.colors

    SmartisanBottomSheet(
        show = show,
        title = "搜索并绑定体重秤",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val guideShape = RoundedCornerShape(8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(guideShape)
                    .background(colors.recessedSubtle)
                    .border(0.5.dp, colors.cardBorder, guideShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.accentPrimary),
                )
                Spacer(Modifier.width(9.dp))
                SmartisanText(
                    text = "请轻踩一下体重秤，待秤面数字亮起后即可被发现",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.textPrimary,
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isScanning) {
                    SmartisanSpinner(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(10.dp))
                }
                SmartisanText(
                    text = status,
                    fontSize = 13.sp,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                if (!isScanning) {
                    Spacer(Modifier.width(8.dp))
                    SmartisanButton(
                        text = "重新扫描",
                        onClick = onRescan,
                        style = SmartisanButtonStyle.Primary,
                        height = 34.dp,
                        fontSize = 12.5.sp,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            if (candidates.isEmpty()) {
                val emptyShape = RoundedCornerShape(10.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(emptyShape)
                        .background(colors.recessedSubtle)
                        .border(0.5.dp, colors.cardBorder, emptyShape),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SmartisanText(
                        text = if (isScanning) "正在监听附近蓝牙广播…" else "暂未发现支持的体重秤",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    SmartisanText(
                        text = "支持小米体重秤 / 体脂秤 (MIBFS·MIBCS) / 标准蓝牙秤",
                        fontSize = 11.sp,
                        color = colors.textTertiary,
                    )
                }
            } else {
                SmartisanCard(modifier = Modifier.fillMaxWidth()) {
                    candidates.forEachIndexed { idx, candidate ->
                        SmartisanSettingRow(
                            title = candidate.name,
                            summary = "${candidate.kind.label} · ${candidate.address}",
                            onClick = { onSelect(candidate) },
                            showChevron = false,
                            endContent = {
                                SmartisanText(
                                    text = "绑定连接",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.accentPrimary,
                                )
                            },
                        )
                        if (idx < candidates.lastIndex) {
                            SmartisanDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartisanWheelPicker(
    value: Int,
    range: IntRange,
    label: (Int) -> String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SmartisanTheme.colors
    val haptic = LocalHapticFeedback.current
    val items = remember(range) { range.toList() }
    val itemCount = items.size
    val repeatCount = 200
    val totalCount = itemCount * repeatCount
    val itemHeight = 38.dp
    val baseOffset = (repeatCount / 2) * itemCount
    val initialIndex = baseOffset + (value - range.first).coerceIn(0, items.lastIndex)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .map { idx -> items[((idx % itemCount) + itemCount) % itemCount] }
            .distinctUntilChanged()
            .collect { picked ->
                if (picked != value) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(picked)
                }
            }
    }

    val centeredIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }

    Box(
        modifier = modifier.height(itemHeight * 5),
        contentAlignment = Alignment.Center,
    ) {
        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(vertical = itemHeight * 2),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(totalCount) { index ->
                val v = items[((index % itemCount) + itemCount) % itemCount]
                val isSelected = index == centeredIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    SmartisanText(
                        text = label(v),
                        fontSize = if (isSelected) 17.5.sp else 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                        color = if (isSelected) colors.textPrimary else colors.textTertiary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(itemHeight * 1.4f)
                .background(Brush.verticalGradient(listOf(colors.card, Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(itemHeight * 1.4f)
                .background(Brush.verticalGradient(listOf(Color.Transparent, colors.card))),
        )
    }
}

@Composable
fun SmartisanTimePickerSheet(
    target: TimePickerTarget?,
    morningStart: Int,
    morningEnd: Int,
    onConfirm: (newStart: Int, newEnd: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SmartisanTheme.colors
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

    SmartisanBottomSheet(
        show = target != null,
        title = if (activeTarget == TimePickerTarget.MORNING_END) "选择上午结束时间" else "选择上午开始时间",
        onDismissRequest = onDismiss,
    ) {
        if (activeTarget == null) return@SmartisanBottomSheet
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SmartisanText(
                text = if (isValid) {
                    "上午：${WeighingPeriods(previewStart, previewEnd).morningRange()}  ·  下午：${WeighingPeriods(previewStart, previewEnd).afternoonRange()}"
                } else {
                    "开始时间与结束时间不能相同"
                },
                fontSize = 12.sp,
                fontFeatureSettings = "tnum",
                color = if (isValid) colors.textSecondary else colors.accentHammerRed,
            )

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.recessedSubtle)
                        .border(0.5.dp, colors.hairline, RoundedCornerShape(8.dp)),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    SmartisanWheelPicker(
                        value = selectedHour,
                        range = 0..23,
                        label = { String.format(Locale.US, "%02d 时", it) },
                        onValueChange = { selectedHour = it },
                        modifier = Modifier.weight(1f),
                    )
                    SmartisanText(
                        text = ":",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    SmartisanWheelPicker(
                        value = selectedMinute,
                        range = 0..59,
                        label = { String.format(Locale.US, "%02d 分", it) },
                        onValueChange = { selectedMinute = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SmartisanButton(
                    text = "取消",
                    onClick = onDismiss,
                    style = SmartisanButtonStyle.Secondary,
                    height = 44.dp,
                    modifier = Modifier.weight(1f),
                )
                SmartisanButton(
                    text = "确定生效",
                    onClick = {
                        if (isValid) {
                            onConfirm(previewStart, previewEnd)
                        }
                    },
                    enabled = isValid,
                    style = SmartisanButtonStyle.Primary,
                    height = 44.dp,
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

    SmartisanModalDialog(
        show = updateInfo != null,
        title = activeInfo?.let { "发现新版本 ${it.tagName}" } ?: "版本更新",
        summary = activeInfo?.body?.ifBlank { "下载完成后将自动拉起系统安装，本机记录与设置完整保留。" },
        onDismissRequest = onDismiss,
    ) {
        val info = activeInfo ?: return@SmartisanModalDialog
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmartisanButton(
                text = "稍后",
                onClick = onDismiss,
                style = SmartisanButtonStyle.Secondary,
                height = 44.dp,
                modifier = Modifier.weight(1f),
            )
            SmartisanButton(
                text = "立即更新",
                onClick = { onConfirm(info) },
                style = SmartisanButtonStyle.Primary,
                height = 44.dp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
