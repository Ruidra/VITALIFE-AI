package com.example.ui.theme

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VitalifeBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val ext = LocalVitalifeColors.current
    val bgBrush = if (ext.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                NavyDeep,
                Color(0xFF0B1636),
                Color(0xFF070E22)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                IceBackground,
                Color(0xFFE7F0FF),
                IceBackground
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        // Subtle ambient futuristic health-tech glow orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ext.cyanAccent.copy(alpha = if (ext.isDark) 0.11f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                    radius = size.width * 0.58f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.08f),
                radius = size.width * 0.58f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ext.violetAccent.copy(alpha = if (ext.isDark) 0.10f else 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.78f),
                    radius = size.width * 0.62f
                ),
                center = Offset(size.width * 0.12f, size.height * 0.78f),
                radius = size.width * 0.62f
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalVitalifeColors.current
    val shape = RoundedCornerShape(22.dp)
    val cardModifier = if (onClick != null) {
        modifier
            .animateContentSize()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        modifier.animateContentSize()
    }

    val borderBrush = if (borderColor != null) {
        Brush.linearGradient(listOf(borderColor, borderColor.copy(alpha = 0.4f)))
    } else {
        Brush.linearGradient(
            listOf(
                ext.cyanAccent.copy(alpha = if (ext.isDark) 0.30f else 0.20f),
                ext.violetAccent.copy(alpha = if (ext.isDark) 0.22f else 0.14f),
                ext.glassBorder
            )
        )
    }

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = ext.glassBg,
        tonalElevation = if (ext.isDark) 2.dp else 4.dp,
        shadowElevation = if (ext.isDark) 2.dp else 6.dp,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val ext = LocalVitalifeColors.current
    val gradient = Brush.horizontalGradient(
        colors = listOf(ext.cyanAccent, ext.blueAccent, ext.violetAccent)
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (enabled) gradient else Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NeonProgressRing(
    progress: Float,
    centerLabel: String,
    subLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    strokeWidth: Dp = 11.dp,
    startColor: Color? = null,
    endColor: Color? = null
) {
    val ext = LocalVitalifeColors.current
    val c1 = startColor ?: ext.cyanAccent
    val c2 = endColor ?: ext.violetAccent
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 750),
        label = "ringProgress"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(c1, c2, c1)),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AnimatedBmiGauge(
    bmiValue: Double,
    modifier: Modifier = Modifier
) {
    val ext = LocalVitalifeColors.current
    val clamped = ((bmiValue - 12.0) / (40.0 - 12.0)).toFloat().coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 800),
        label = "bmiGauge"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val pointerColor = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(152.dp)
    ) {
        val strokePx = 18.dp.toPx()
        val diameter = minOf(size.width * 0.76f, (size.height - 20.dp.toPx()) * 2f)
        val left = (size.width - diameter) / 2f
        val top = 16.dp.toPx()
        val arcSize = Size(diameter, diameter)

        drawArc(
            color = trackColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(left, top),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        drawArc(
            brush = Brush.horizontalGradient(
                listOf(ext.cyanAccent, ext.mintSuccess, ext.amberWarning, ext.coralAlert)
            ),
            startAngle = 180f,
            sweepAngle = 180f * animatedRatio,
            useCenter = false,
            topLeft = Offset(left, top),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        val angleRad = (180.0 + 180.0 * animatedRatio) * PI / 180.0
        val centerX = left + diameter / 2f
        val centerY = top + diameter / 2f
        val radius = diameter / 2f
        val knobX = centerX + (radius * cos(angleRad)).toFloat()
        val knobY = centerY + (radius * sin(angleRad)).toFloat()

        drawCircle(
            color = pointerColor,
            radius = 10.dp.toPx(),
            center = Offset(knobX, knobY)
        )
        drawCircle(
            color = ext.cyanAccent,
            radius = 5.dp.toPx(),
            center = Offset(knobX, knobY)
        )
    }
}

@Composable
fun BarChartCard(
    values: List<Pair<String, Float>>,
    maxValue: Float,
    barColorStart: Color,
    barColorEnd: Color,
    modifier: Modifier = Modifier
) {
    val safeMax = maxOf(maxValue, 1f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
        ) {
            if (values.isEmpty()) return@Canvas
            val count = values.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.44f).coerceAtMost(28.dp.toPx())
            values.forEachIndexed { index, (_, v) ->
                val ratio = (v / safeMax).coerceIn(0f, 1f)
                val x = slotWidth * index + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val barHeight = (size.height * ratio).coerceAtLeast(if (v > 0f) 10f else 0f)
                if (barHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(barColorStart, barColorEnd)),
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            values.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun FormattedAiText(
    rawText: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val normalized = rawText
        .replace(Regex("(?m)^\\s*[\\*\\-]\\s+"), "• ")
        .replace(Regex("(?m)^#{1,3}\\s+"), "")

    val annotated = buildAnnotatedString {
        var cursor = 0
        val boldRegex = Regex("\\*\\*(.+?)\\*\\*")
        for (match in boldRegex.findAll(normalized)) {
            if (match.range.first > cursor) {
                append(normalized.substring(cursor, match.range.first))
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(match.groupValues[1])
            }
            cursor = match.range.last + 1
        }
        if (cursor < normalized.length) {
            append(normalized.substring(cursor))
        }
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge,
        color = textColor,
        modifier = modifier
    )
}
