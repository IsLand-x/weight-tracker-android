/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanCompactFontFamily
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanTheme

@Composable
fun SmartisanText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SmartisanTheme.colors.textPrimary,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    fontFeatureSettings: String? = null,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle? = null,
) {
    val resolved = (style ?: TextStyle(
        fontFamily = SmartisanCompactFontFamily,
        fontSize = fontSize,
        fontWeight = fontWeight,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
    )).copy(
        color = color,
        fontFeatureSettings = fontFeatureSettings ?: style?.fontFeatureSettings,
        textAlign = textAlign,
    )
    BasicText(
        text = text,
        modifier = modifier,
        style = resolved,
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun SmartisanText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle = TextStyle(fontFamily = SmartisanCompactFontFamily),
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style,
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun SmartisanIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = rememberVectorPainter(imageVector),
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier,
    )
}

@Composable
fun SmartisanCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SmartisanTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .shadow(
                elevation = 1.5.dp,
                shape = shape,
                ambientColor = colors.contactShadow,
                spotColor = colors.contactShadow,
            )
            .clip(shape)
            .background(colors.card)
            .border(0.5.dp, colors.cardBorder, shape)
            .drawWithContent {
                drawContent()
                val inset = cornerRadius.toPx().coerceAtMost(size.width / 3f)
                drawLine(
                    color = colors.innerHighlight,
                    start = Offset(inset * 0.45f, 0.5f),
                    end = Offset(size.width - inset * 0.45f, 0.5f),
                    strokeWidth = 1f,
                )
            }
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun SmartisanDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 16.dp,
    endIndent: Dp = 16.dp,
) {
    val colors = SmartisanTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startIndent, end = endIndent)
            .height(0.5.dp)
            .background(colors.hairline),
    )
}

@Composable
fun SmartisanSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = SmartisanTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SmartisanText(
            text = text,
            style = SmartisanTheme.typography.sectionHeader,
            color = colors.textSecondary,
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun SmartisanTopBar(
    title: String,
    scrolled: Boolean = false,
    modifier: Modifier = Modifier,
    trailing: (@Composable BoxScope.() -> Unit)? = null,
) {
    val colors = SmartisanTheme.colors
    val shadowElevation by animateDpAsState(
        targetValue = if (scrolled) 3.dp else 1.dp,
        animationSpec = tween(160),
        label = "topBarShadow",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(1f)
            .shadow(
                elevation = shadowElevation,
                ambientColor = colors.barContactShadow,
                spotColor = colors.barContactShadow,
            )
            .background(Brush.verticalGradient(listOf(colors.barGradientTop, colors.barGradientBottom)))
            .drawWithContent {
                drawContent()
                drawLine(
                    color = colors.barTopHighlight,
                    start = Offset(0f, 0.5f),
                    end = Offset(size.width, 0.5f),
                    strokeWidth = 1f,
                )
            }
            .statusBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            SmartisanText(
                text = title,
                style = SmartisanTheme.typography.topBarTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 72.dp),
            )
            if (trailing != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp),
                    contentAlignment = Alignment.CenterEnd,
                    content = trailing,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(colors.barDivider),
        )
    }
}

data class SmartisanNavItem(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit,
)

@Composable
fun SmartisanBottomBar(
    items: List<SmartisanNavItem>,
    modifier: Modifier = Modifier,
) {
    val colors = SmartisanTheme.colors
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(1f)
            .shadow(
                elevation = 2.dp,
                ambientColor = colors.barContactShadow,
                spotColor = colors.barContactShadow,
            )
            .background(Brush.verticalGradient(listOf(colors.barGradientTop, colors.barGradientBottom)))
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(colors.barDivider),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.barTopHighlight),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.94f else 1f,
                    animationSpec = tween(
                        durationMillis = if (pressed) 90 else 140,
                        easing = FastOutSlowInEasing,
                    ),
                    label = "navScale",
                )
                val tint = if (item.selected) colors.accentPrimary else colors.textSecondary

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (!item.selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                item.onClick()
                            },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SmartisanIcon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    SmartisanText(
                        text = item.label,
                        fontSize = 10.5.sp,
                        fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun SmartisanSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = SmartisanTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 600f),
        label = "switchProgress",
    )
    val thumbStretch by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "switchStretch",
    )

    val offTop = if (colors.isDark) Color(0xFF27272C) else Color(0xFFD4D2CC)
    val offBottom = if (colors.isDark) Color(0xFF323238) else Color(0xFFE2E0DA)
    val offBorder = if (colors.isDark) Color(0xFF404047) else Color(0xFFC4C2BA)
    val offShadow = if (colors.isDark) Color(0x40000000) else Color(0x1F000000)

    val onTop = colors.accentPrimaryBottom
    val onBottom = colors.accentPrimaryTop
    val onBorder = colors.accentPrimaryBorder
    val onShadow = if (colors.isDark) Color(0x33000000) else Color(0x29000000)

    val thumbTop = if (colors.isDark) Color(0xFFF2F1EE) else Color(0xFFFFFFFF)
    val thumbBottom = if (colors.isDark) Color(0xFFE2E1DC) else Color(0xFFF3F2EE)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 48.dp, height = 28.dp)) {
            val w = size.width
            val h = size.height
            val corner = CornerRadius(h / 2f, h / 2f)

            fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
                red = a.red + (b.red - a.red) * t,
                green = a.green + (b.green - a.green) * t,
                blue = a.blue + (b.blue - a.blue) * t,
                alpha = a.alpha + (b.alpha - a.alpha) * t,
            )

            val trackTop = lerpColor(offTop, onTop, thumbProgress)
            val trackBottom = lerpColor(offBottom, onBottom, thumbProgress)
            val trackBorder = lerpColor(offBorder, onBorder, thumbProgress)
            val innerShadow = lerpColor(offShadow, onShadow, thumbProgress)

            drawRoundRect(
                brush = Brush.verticalGradient(listOf(trackTop, trackBottom)),
                cornerRadius = corner,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(innerShadow, Color.Transparent),
                    startY = 0f,
                    endY = 4.dp.toPx(),
                ),
                cornerRadius = corner,
            )
            drawRoundRect(
                color = trackBorder,
                cornerRadius = corner,
                style = Stroke(width = 0.5.dp.toPx()),
            )

            val inset = 2.dp.toPx()
            val thumbH = h - inset * 2f
            val thumbW = thumbH + (2.5.dp.toPx() * thumbStretch)
            val travel = (w - inset * 2f - thumbW).coerceAtLeast(0f)
            val left = inset + travel * thumbProgress
            val top = inset
            val thumbCorner = CornerRadius(thumbH / 2f, thumbH / 2f)

            drawRoundRect(
                color = Color(0x28000000),
                topLeft = Offset(left, top + 1.2.dp.toPx()),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(thumbTop, thumbBottom),
                    startY = top,
                    endY = top + thumbH,
                ),
                topLeft = Offset(left, top),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
            )
            drawRoundRect(
                color = Color(0x88FFFFFF),
                topLeft = Offset(left + 0.8f, top + 0.8f),
                size = Size(thumbW - 1.6f, thumbH - 1.6f),
                cornerRadius = thumbCorner,
                style = Stroke(width = 0.75f),
            )
            drawRoundRect(
                color = Color(0x24000000),
                topLeft = Offset(left, top),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
                style = Stroke(width = 0.5.dp.toPx()),
            )
        }
    }
}

@Composable
fun SmartisanSegmentedControl(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    unselectedLabelColors: Map<Int, Color> = emptyMap(),
) {
    if (tabs.isEmpty()) return
    val colors = SmartisanTheme.colors
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedTabIndex.coerceIn(0, tabs.lastIndex)
    val outerShape = RoundedCornerShape(9.dp)
    val thumbShape = RoundedCornerShape(7.dp)
    val thumbColor = if (colors.isDark) Color(0xFF2A2A2F) else colors.card
    val thumbBorder = if (colors.isDark) Color(0xFF3C3C42) else colors.cardBorder

    BoxWithConstraints(
        modifier = modifier
            .height(36.dp)
            .clip(outerShape)
            .background(colors.recessed)
            .border(0.5.dp, colors.cardBorder, outerShape)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x14000000), Color.Transparent),
                        startY = 0f,
                        endY = 2.dp.toPx(),
                    ),
                )
            }
            .padding(2.5.dp),
    ) {
        val segmentWidth = maxWidth / tabs.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 520f),
            label = "segmentThumb",
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = 1.dp,
                    shape = thumbShape,
                    ambientColor = colors.contactShadow,
                    spotColor = colors.contactShadow,
                )
                .clip(thumbShape)
                .background(thumbColor)
                .border(0.5.dp, thumbBorder, thumbShape),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                val textColor = when {
                    selected -> colors.textPrimary
                    unselectedLabelColors.containsKey(idx) -> unselectedLabelColors.getValue(idx)
                    else -> colors.textSecondary
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTabSelected(idx)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SmartisanText(
                        text = label,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFeatureSettings = "tnum",
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

enum class SmartisanButtonStyle {
    Primary,
    Secondary,
    Danger,
    DangerSubtle,
}

@Composable
fun SmartisanButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: SmartisanButtonStyle = SmartisanButtonStyle.Secondary,
    enabled: Boolean = true,
    height: Dp = 46.dp,
    fontSize: TextUnit = 15.sp,
) {
    val colors = SmartisanTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = tween(
            durationMillis = if (pressed) 90 else 140,
            easing = FastOutSlowInEasing,
        ),
        label = "btnScale",
    )

    val (topColor, bottomColor, borderColor, textColor) = when (style) {
        SmartisanButtonStyle.Primary -> Quad(
            colors.accentPrimaryTop,
            colors.accentPrimaryBottom,
            colors.accentPrimaryBorder,
            colors.onAccentSolid,
        )
        SmartisanButtonStyle.Secondary -> if (colors.isDark) {
            Quad(Color(0xFF2A2A2F), Color(0xFF222226), Color(0xFF3A3A40), colors.textPrimary)
        } else {
            Quad(Color(0xFFFFFFFF), Color(0xFFF3F1EC), Color(0xFFD4D2CA), colors.textPrimary)
        }
        SmartisanButtonStyle.Danger -> Quad(
            colors.accentHammerRedTop,
            colors.accentHammerRedBottom,
            colors.accentHammerRedBottom,
            colors.onAccentSolid,
        )
        SmartisanButtonStyle.DangerSubtle -> if (colors.isDark) {
            Quad(Color(0xFF2A2A2F), Color(0xFF222226), Color(0xFF3A3A40), colors.accentHammerRed)
        } else {
            Quad(Color(0xFFFFFFFF), Color(0xFFF3F1EC), Color(0xFFD4D2CA), colors.accentHammerRed)
        }
    }

    val shape = RoundedCornerShape(9.dp)
    val gradientColors = if (pressed && enabled) listOf(bottomColor, topColor) else listOf(topColor, bottomColor)

    Box(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 0.dp else 1.dp,
                shape = shape,
                ambientColor = colors.contactShadow,
                spotColor = colors.contactShadow,
            )
            .clip(shape)
            .background(Brush.verticalGradient(gradientColors))
            .border(0.5.dp, borderColor, shape)
            .drawWithContent {
                drawContent()
                if (pressed && enabled) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x1F000000), Color.Transparent),
                            startY = 0f,
                            endY = 2.dp.toPx(),
                        ),
                    )
                } else {
                    drawLine(
                        color = if (style == SmartisanButtonStyle.Primary || style == SmartisanButtonStyle.Danger) {
                            Color(0x2EFFFFFF)
                        } else {
                            colors.innerHighlight
                        },
                        start = Offset(4.dp.toPx(), 0.5f),
                        end = Offset(size.width - 4.dp.toPx(), 0.5f),
                        strokeWidth = 1f,
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        SmartisanText(
            text = text,
            color = textColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun SmartisanTag(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color = contentColor.copy(alpha = 0.20f),
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(0.5.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 3.5.dp),
        contentAlignment = Alignment.Center,
    ) {
        SmartisanText(
            text = text,
            style = SmartisanTheme.typography.badgeLabel,
            color = contentColor,
            fontFeatureSettings = "tnum",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SmartisanTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = SmartisanTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(8.dp)
    val bg = if (colors.isDark) colors.recessed else colors.recessedSubtle
    val borderWidth = if (focused || isError) 1.5.dp else 0.5.dp
    val borderColor = when {
        isError -> colors.accentHammerRed
        focused -> colors.accentPrimary
        else -> colors.cardBorder
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(bg)
            .border(borderWidth, borderColor, shape)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x10000000), Color.Transparent),
                        startY = 0f,
                        endY = 2.dp.toPx(),
                    ),
                )
            }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            interactionSource = interactionSource,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            textStyle = TextStyle(
                fontFamily = SmartisanCompactFontFamily,
                fontSize = 14.sp,
                color = colors.textPrimary,
                fontFeatureSettings = "tnum",
            ),
            cursorBrush = SolidColor(colors.accentPrimary),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    SmartisanText(
                        text = placeholder,
                        fontSize = 14.sp,
                        color = colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                inner()
            },
        )
    }
}

@Composable
fun SmartisanSettingRow(
    title: String,
    summary: String? = null,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
    modifier: Modifier = Modifier,
    endContent: (@Composable () -> Unit)? = null,
) {
    val colors = SmartisanTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .background(if (pressed && onClick != null) colors.cardPressed else Color.Transparent)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SmartisanText(
                text = title,
                style = SmartisanTheme.typography.rowTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                SmartisanText(
                    text = summary,
                    style = SmartisanTheme.typography.rowSubtitle,
                    color = colors.textSecondary,
                )
            }
        }
        if (endContent != null) {
            Spacer(Modifier.width(12.dp))
            endContent()
        }
        if (showChevron) {
            Spacer(Modifier.width(6.dp))
            SmartisanIcon(
                imageVector = WeightIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
fun SmartisanSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    val colors = SmartisanTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .background(if (pressed && enabled) colors.cardPressed else Color.Transparent)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SmartisanText(
                text = title,
                style = SmartisanTheme.typography.rowTitle,
                color = colors.textPrimary,
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                SmartisanText(
                    text = summary,
                    style = SmartisanTheme.typography.rowSubtitle,
                    color = colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        SmartisanSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
fun SmartisanSpinner(
    modifier: Modifier = Modifier.size(16.dp),
    color: Color = SmartisanTheme.colors.accentPrimary,
) {
    val transition = rememberInfiniteTransition(label = "spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spinAngle",
    )
    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        drawArc(
            color = color.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 105f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}
