package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.KitchenBackgroundPattern
import com.example.ui.theme.KitchenBorderStyle
import com.example.ui.theme.KitchenTheme
import com.example.ui.theme.KitchenThemeSpec
import com.example.ui.theme.LocalKitchenTheme
import com.example.ui.theme.PostItTape
import com.example.ui.theme.PostItYellow
import kotlin.math.min

/**
 * Draws a culinary background pattern matching the active theme:
 * ruled notebook, bistro menu linen, bakery parchment dots, or chef chalkboard.
 */
@Composable
fun Modifier.notebookPaperBackground(
    lineSpacingDp: Float = 32f,
    marginOffsetDp: Float = 40f,
    showBinderHoles: Boolean = true
): Modifier {
    val theme = LocalKitchenTheme.current
    val lineColor = theme.notebookRuledLine
    val marginColor = theme.notebookMarginRed
    val holeOuter = theme.binderHoleOuter
    val holeInner = theme.binderHoleInner
    val pattern = theme.backgroundPattern

    return this.drawBehind {
        val spacingPx = lineSpacingDp * density
        val marginPx = marginOffsetDp * density
        val glowRadius = (size.maxDimension * 0.72f).coerceAtLeast(1f)

        when (pattern) {
            KitchenBackgroundPattern.RULED_NOTEBOOK -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x33FFFDF7), Color.Transparent),
                        center = Offset(size.width * 0.55f, size.height * 0.16f),
                        radius = glowRadius
                    )
                )

                var y = spacingPx
                while (y < size.height) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.62f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.2f * density
                    )
                    y += spacingPx
                }

                drawLine(
                    color = marginColor.copy(alpha = 0.52f),
                    start = Offset(marginPx, 0f),
                    end = Offset(marginPx, size.height),
                    strokeWidth = 1.8f * density
                )

                if (showBinderHoles && marginPx > 20f) {
                    val holeX = marginPx * 0.45f
                    val holeRadius = 4.5f * density
                    var holeY = 48f * density
                    val holeSpacing = 80f * density

                    while (holeY < size.height - 24f * density) {
                        drawCircle(
                            color = holeOuter,
                            radius = holeRadius,
                            center = Offset(holeX, holeY)
                        )
                        drawCircle(
                            color = holeInner,
                            radius = holeRadius - 1.2f * density,
                            center = Offset(holeX, holeY)
                        )
                        holeY += holeSpacing
                    }
                }
            }

            KitchenBackgroundPattern.MENU_LINEN -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x36FFFDF6), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.15f),
                        radius = glowRadius
                    )
                )

                var y = spacingPx * 1.15f
                while (y < size.height) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.48f),
                        start = Offset(marginPx * 0.55f, y),
                        end = Offset(size.width - marginPx * 0.35f, y),
                        strokeWidth = 0.9f * density
                    )
                    y += spacingPx * 1.15f
                }

                drawLine(
                    color = marginColor.copy(alpha = 0.58f),
                    start = Offset(marginPx * 0.38f, 0f),
                    end = Offset(marginPx * 0.38f, size.height),
                    strokeWidth = 1.6f * density
                )
                drawLine(
                    color = marginColor.copy(alpha = 0.30f),
                    start = Offset(marginPx * 0.50f, 0f),
                    end = Offset(marginPx * 0.50f, size.height),
                    strokeWidth = 0.9f * density
                )
            }

            KitchenBackgroundPattern.BAKERY_DOTS -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x2EFFECEF), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.18f),
                        radius = glowRadius
                    )
                )

                val dotStep = 26f * density
                val dotRadius = 1.35f * density
                var rowIdx = 0
                var y = dotStep * 0.8f
                while (y < size.height) {
                    var colIdx = 0
                    var x = dotStep * 0.8f
                    while (x < size.width) {
                        val isSugarAccent = (rowIdx + colIdx) % 5 == 0
                        drawCircle(
                            color = if (isSugarAccent) {
                                marginColor.copy(alpha = 0.32f)
                            } else {
                                lineColor.copy(alpha = 0.72f)
                            },
                            radius = if (isSugarAccent) dotRadius * 1.15f else dotRadius,
                            center = Offset(x, y)
                        )
                        x += dotStep
                        colIdx++
                    }
                    y += dotStep
                    rowIdx++
                }

                drawLine(
                    color = marginColor.copy(alpha = 0.44f),
                    start = Offset(marginPx * 0.55f, 0f),
                    end = Offset(marginPx * 0.55f, size.height),
                    strokeWidth = 1.6f * density
                )
            }

            KitchenBackgroundPattern.CHALKBOARD -> {
                // Overhead kitchen-pass warm slate glow fading into deeper slate perimeter
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x28353B40), Color(0x20090B0C)),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = glowRadius
                    )
                )

                var y = spacingPx * 1.1f
                while (y < size.height) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.52f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.85f * density
                    )
                    y += spacingPx * 1.1f
                }

                drawLine(
                    color = marginColor.copy(alpha = 0.46f),
                    start = Offset(marginPx * 0.42f, 0f),
                    end = Offset(marginPx * 0.42f, size.height),
                    strokeWidth = 1.6f * density
                )
            }
        }
    }
}

private fun buildChamferedPath(
    width: Float,
    height: Float,
    inset: Float,
    cut: Float
): Path {
    val left = inset
    val top = inset
    val right = (width - inset).coerceAtLeast(left + 1f)
    val bottom = (height - inset).coerceAtLeast(top + 1f)
    val maxCut = min((right - left) / 2.2f, (bottom - top) / 2.2f).coerceAtLeast(0f)
    val c = cut.coerceIn(0f, maxCut)
    return Path().apply {
        moveTo(left + c, top)
        lineTo(right - c, top)
        lineTo(right, top + c)
        lineTo(right, bottom - c)
        lineTo(right - c, bottom)
        lineTo(left + c, bottom)
        lineTo(left, bottom - c)
        lineTo(left, top + c)
        close()
    }
}

private fun DrawScope.drawThemeBorder(
    borderStyle: KitchenBorderStyle,
    effectiveColor: Color,
    strokeWidthDp: Float,
    cornerRadiusDp: Float
) {
    if (size.width <= 2f || size.height <= 2f) return
    val strokeWidthPx = (strokeWidthDp * density).coerceAtLeast(1f)
    val halfStroke = strokeWidthPx / 2f
    val maxRadius = (size.minDimension / 2f).coerceAtLeast(1f)

    when (borderStyle) {
        KitchenBorderStyle.SKETCHED_DOUBLE -> {
            val radiusPx = (cornerRadiusDp * density).coerceIn(1f, maxRadius)
            drawRoundRect(
                color = effectiveColor,
                topLeft = Offset(halfStroke, halfStroke),
                size = Size((size.width - strokeWidthPx).coerceAtLeast(1f), (size.height - strokeWidthPx).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = strokeWidthPx)
            )
            if (size.minDimension > 20f * density) {
                val inset = strokeWidthPx + 1.5f
                drawRoundRect(
                    color = effectiveColor.copy(alpha = 0.35f),
                    topLeft = Offset(inset, inset),
                    size = Size(
                        (size.width - inset * 2f).coerceAtLeast(1f),
                        (size.height - inset * 2f).coerceAtLeast(1f)
                    ),
                    cornerRadius = CornerRadius((radiusPx - inset).coerceAtLeast(1f), (radiusPx - inset).coerceAtLeast(1f)),
                    style = Stroke(width = 1f * density)
                )
            }
        }

        KitchenBorderStyle.EDITORIAL_DOUBLE_FRAME -> {
            // Crisp architectural French-menu outer border + recessed hairline inset rule
            val crispCorner = if (cornerRadiusDp >= 22f && size.width == size.height) {
                maxRadius
            } else {
                min(cornerRadiusDp, 4f) * density
            }.coerceIn(1f, maxRadius)
            val outerStroke = (strokeWidthPx * 0.85f).coerceAtLeast(1f)
            val outerHalf = outerStroke / 2f
            drawRoundRect(
                color = effectiveColor.copy(alpha = 0.92f),
                topLeft = Offset(outerHalf, outerHalf),
                size = Size((size.width - outerStroke).coerceAtLeast(1f), (size.height - outerStroke).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(crispCorner, crispCorner),
                style = Stroke(width = outerStroke)
            )
            if (size.minDimension > 26f * density) {
                val innerInset = outerStroke + 2.8f * density
                val innerCorner = (crispCorner - 1f * density).coerceAtLeast(0.5f)
                drawRoundRect(
                    color = effectiveColor.copy(alpha = 0.34f),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(
                        (size.width - innerInset * 2f).coerceAtLeast(1f),
                        (size.height - innerInset * 2f).coerceAtLeast(1f)
                    ),
                    cornerRadius = CornerRadius(innerCorner, innerCorner),
                    style = Stroke(width = 0.9f * density)
                )
            }
        }

        KitchenBorderStyle.BAKERY_SOFT_STITCH -> {
            // Smooth puffy outer icing edge + dashed pastry stitch inside
            val softCorner = (maxOf(cornerRadiusDp, 14f) * density).coerceIn(1f, maxRadius)
            drawRoundRect(
                color = effectiveColor.copy(alpha = 0.72f),
                topLeft = Offset(halfStroke, halfStroke),
                size = Size((size.width - strokeWidthPx).coerceAtLeast(1f), (size.height - strokeWidthPx).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(softCorner, softCorner),
                style = Stroke(width = strokeWidthPx)
            )
            if (size.minDimension > 26f * density) {
                val stitchInset = strokeWidthPx + 3.2f * density
                val stitchCorner = (softCorner - stitchInset).coerceAtLeast(2f)
                drawRoundRect(
                    color = effectiveColor.copy(alpha = 0.36f),
                    topLeft = Offset(stitchInset, stitchInset),
                    size = Size(
                        (size.width - stitchInset * 2f).coerceAtLeast(1f),
                        (size.height - stitchInset * 2f).coerceAtLeast(1f)
                    ),
                    cornerRadius = CornerRadius(stitchCorner, stitchCorner),
                    style = Stroke(
                        width = 1.1f * density,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * density, 4f * density), 0f)
                    )
                )
            }
        }

        KitchenBorderStyle.CHALK_DASHED -> {
            // Chamfered kitchen-ticket path with dashed chalk perimeter + inner hairline
            val cutPx = (cornerRadiusDp.coerceIn(4f, 11f) * density)
            val outerPath = buildChamferedPath(
                width = size.width,
                height = size.height,
                inset = halfStroke,
                cut = cutPx
            )
            drawPath(
                path = outerPath,
                color = effectiveColor.copy(alpha = 0.92f),
                style = Stroke(
                    width = strokeWidthPx,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f * density, 4.5f * density), 0f)
                )
            )
            if (size.minDimension > 26f * density) {
                val innerInset = strokeWidthPx + 2.4f * density
                val innerPath = buildChamferedPath(
                    width = size.width,
                    height = size.height,
                    inset = innerInset,
                    cut = (cutPx - 1.5f * density).coerceAtLeast(1f)
                )
                drawPath(
                    path = innerPath,
                    color = effectiveColor.copy(alpha = 0.24f),
                    style = Stroke(width = 0.9f * density)
                )
            }
        }
    }
}

/**
 * Draws a border tailored to the active culinary theme:
 * hand-drawn double ink (Classic), editorial menu frame (Bistro),
 * soft dashed pastry stitch (Bakery), or dashed chamfered chalk (Chalkboard).
 */
@Composable
fun Modifier.sketchedBorder(
    color: Color = Color.Unspecified,
    strokeWidthDp: Float = 2f,
    cornerRadiusDp: Float = 4f,
    themeOverride: KitchenThemeSpec? = null
): Modifier {
    val activeTheme = themeOverride ?: LocalKitchenTheme.current
    val effectiveColor = if (color != Color.Unspecified) {
        color
    } else {
        activeTheme.charcoalInk.copy(alpha = 0.85f)
    }
    val effectiveRadius = when (activeTheme.borderStyle) {
        KitchenBorderStyle.SKETCHED_DOUBLE -> cornerRadiusDp
        KitchenBorderStyle.EDITORIAL_DOUBLE_FRAME -> if (cornerRadiusDp >= 22f) cornerRadiusDp else min(cornerRadiusDp, 4f)
        KitchenBorderStyle.BAKERY_SOFT_STITCH -> maxOf(cornerRadiusDp, 16f)
        KitchenBorderStyle.CHALK_DASHED -> cornerRadiusDp.coerceIn(4f, 11f)
    }

    return this.drawBehind {
        drawThemeBorder(
            borderStyle = activeTheme.borderStyle,
            effectiveColor = effectiveColor,
            strokeWidthDp = strokeWidthDp,
            cornerRadiusDp = effectiveRadius
        )
    }
}

@Composable
fun rememberStampPressState(): Pair<MutableInteractionSource, Float> {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "stampScale"
    )
    return interactionSource to scale
}

/**
 * Tactile click modifier with subtle charcoal ink ripple.
 */
@Composable
fun Modifier.stampClickable(
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this.clickable(
        interactionSource = interactionSource,
        indication = ripple(
            bounded = true,
            color = CharcoalInk.copy(alpha = 0.14f)
        ),
        onClick = onClick
    )
}

/**
 * Theme-adaptive primary action button:
 * - Cuaderno de la Abuela: taped sticky note with sketched double ink border
 * - Bistró Gourmet: sharp editorial menu plaque with brass/burgundy rule accent
 * - Obrador Dulce: plush macaron pill capsule with cream sheen highlight
 * - Pizarra de Chef: chamfered slate ticket with dashed chalk frame & copper bar
 */
@Composable
fun PostItButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    backgroundColor: Color = PostItYellow,
    textColor: Color = Color.Unspecified,
    rotationDegrees: Float = 0f,
    showTape: Boolean = true,
    fontSize: TextUnit = 21.sp,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    themeOverride: KitchenThemeSpec? = null
) {
    val theme = themeOverride ?: LocalKitchenTheme.current
    val resolvedTextColor = if (textColor != Color.Unspecified) textColor else theme.onPostIt
    val effectiveBorder = theme.charcoalInk.copy(alpha = 0.85f)
    val shadowColor = Color(0x33000000)
    val (interactionSource, pressScale) = rememberStampPressState()

    val effectiveRotation = if (theme.allowPlayfulTilt) rotationDegrees else 0f
    val shape = theme.buttonShape
    val shadowElevation = when (theme.theme) {
        KitchenTheme.CLASSIC_NOTEBOOK -> 3.dp
        KitchenTheme.BISTRO_GOURMET -> 1.5.dp
        KitchenTheme.PASTRY_BAKERY -> 4.dp
        KitchenTheme.CHEF_CHALKBOARD -> 2.dp
    }
    val borderCornerDp = when (theme.theme) {
        KitchenTheme.CLASSIC_NOTEBOOK -> 3f
        KitchenTheme.BISTRO_GOURMET -> 2f
        KitchenTheme.PASTRY_BAKERY -> 999f
        KitchenTheme.CHEF_CHALKBOARD -> 7f
    }
    val resolvedPadding = when {
        theme.theme == KitchenTheme.PASTRY_BAKERY && contentPadding == PaddingValues(horizontal = 14.dp, vertical = 8.dp) ->
            PaddingValues(horizontal = 18.dp, vertical = 9.dp)
        else -> contentPadding
    }
    val rowPaddingModifier = if (theme.theme == KitchenTheme.CHEF_CHALKBOARD) {
        Modifier
            .padding(resolvedPadding)
            .padding(start = 5.dp)
    } else {
        Modifier.padding(resolvedPadding)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                rotationZ = effectiveRotation
            }
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .background(backgroundColor, shape)
            .sketchedBorder(
                color = effectiveBorder,
                strokeWidthDp = when (theme.theme) {
                    KitchenTheme.BISTRO_GOURMET -> 1.5f
                    KitchenTheme.PASTRY_BAKERY -> 1.7f
                    KitchenTheme.CHEF_CHALKBOARD -> 1.8f
                    KitchenTheme.CLASSIC_NOTEBOOK -> 1.8f
                },
                cornerRadiusDp = borderCornerDp,
                themeOverride = theme
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(
                    bounded = true,
                    color = theme.charcoalInk.copy(alpha = 0.14f)
                ),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Theme-specific signature ornament anchored accurately to the button frame
        when (theme.theme) {
            KitchenTheme.CLASSIC_NOTEBOOK -> {
                if (showTape) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-4).dp)
                            .size(width = 32.dp, height = 7.dp)
                            .background(theme.postItTape, RoundedCornerShape(1.dp))
                    )
                }
            }
            KitchenTheme.BISTRO_GOURMET -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 3.dp)
                        .size(width = 24.dp, height = 1.8.dp)
                        .background(theme.crimsonMarker.copy(alpha = 0.78f))
                )
            }
            KitchenTheme.PASTRY_BAKERY -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 3.dp)
                        .size(width = 30.dp, height = 3.dp)
                        .background(Color.White.copy(alpha = 0.56f), CircleShape)
                )
            }
            KitchenTheme.CHEF_CHALKBOARD -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 5.dp)
                        .size(width = 3.dp, height = 16.dp)
                        .background(theme.crimsonMarker.copy(alpha = 0.92f), RoundedCornerShape(1.5.dp))
                )
            }
        }

        Row(
            modifier = rowPaddingModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedTextColor,
                    modifier = Modifier
                        .size(18.dp)
                        .padding(end = 4.dp)
                )
            }
            Text(
                text = text,
                fontFamily = theme.displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (theme.theme == KitchenTheme.CLASSIC_NOTEBOOK) fontSize else (fontSize.value * 0.85f).sp,
                color = resolvedTextColor,
                maxLines = maxLines,
                overflow = overflow
            )
        }
    }
}

/**
 * Theme-adaptive filter chip:
 * - Classic: square sticky-tab with subtle tilt
 * - Bistro: sharp menu tag with double hairline rule
 * - Bakery: candy capsule pill with dashed icing stitch
 * - Chalkboard: chamfered ticket chip with dashed chalk outline
 */
@Composable
fun PostItFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selectedColor: Color = PostItYellow,
    rotationDegrees: Float = if (selected) -0.8f else 0f
) {
    val theme = LocalKitchenTheme.current
    val (effectiveBg, effectiveText, strokeColor) = if (selected) {
        Triple(selectedColor, theme.onPostIt, theme.charcoalInk.copy(alpha = 0.92f))
    } else {
        Triple(
            theme.unselectedChipBg,
            theme.charcoalInk.copy(alpha = if (theme.isDark) 0.88f else 0.78f),
            theme.charcoalInk.copy(alpha = if (theme.isDark) 0.50f else 0.36f)
        )
    }
    val (interactionSource, pressScale) = rememberStampPressState()
    val effectiveRotation = if (theme.allowPlayfulTilt) rotationDegrees else 0f
    val chipShape = theme.chipShape
    val cornerDp = when (theme.theme) {
        KitchenTheme.CLASSIC_NOTEBOOK -> 3f
        KitchenTheme.BISTRO_GOURMET -> 2f
        KitchenTheme.PASTRY_BAKERY -> 999f
        KitchenTheme.CHEF_CHALKBOARD -> 6f
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                rotationZ = effectiveRotation
            }
            .shadow(
                elevation = if (selected) 3.dp else 1.dp,
                shape = chipShape
            )
            .clip(chipShape)
            .background(effectiveBg, chipShape)
            .sketchedBorder(
                color = strokeColor,
                strokeWidthDp = if (selected) 2f else 1.2f,
                cornerRadiusDp = cornerDp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(
                    bounded = true,
                    color = theme.charcoalInk.copy(alpha = 0.14f)
                ),
                onClick = onClick
            )
            .padding(
                horizontal = if (theme.theme == KitchenTheme.PASTRY_BAKERY) 15.dp else 12.dp,
                vertical = 6.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = effectiveText,
                    modifier = Modifier
                        .size(15.dp)
                        .padding(end = 4.dp)
                )
            }
            val isClassic = theme.theme == KitchenTheme.CLASSIC_NOTEBOOK
            Text(
                text = text,
                fontFamily = CaveatFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = when {
                    isClassic && selected -> 19.sp
                    isClassic -> 17.sp
                    selected -> 15.5.sp
                    else -> 14.5.sp
                },
                color = effectiveText
            )
        }
    }
}

/**
 * Theme-adaptive note/callout card container:
 * - Classic: taped Post-It card with slight tilt
 * - Bistro: structured menu card with top brass/burgundy ornament bar
 * - Bakery: pillowy pastry card with 3 pastel sugar-pearl dots
 * - Chalkboard: chamfered slate plaque with dashed chalk frame & copper chalk accent
 */
@Composable
fun PostItCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = PostItYellow,
    rotationDegrees: Float = 0f,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalKitchenTheme.current
    val borderInk = theme.charcoalInk.copy(alpha = 0.8f)
    val effectiveRotation = if (theme.allowPlayfulTilt) rotationDegrees else 0f
    val cardShape = theme.cardShape
    val borderRadiusDp = when (theme.theme) {
        KitchenTheme.CLASSIC_NOTEBOOK -> 4f
        KitchenTheme.BISTRO_GOURMET -> 4f
        KitchenTheme.PASTRY_BAKERY -> 22f
        KitchenTheme.CHEF_CHALKBOARD -> 10f
    }

    Box(
        modifier = modifier
            .rotate(effectiveRotation)
            .shadow(
                elevation = if (theme.theme == KitchenTheme.PASTRY_BAKERY) 4.dp else 3.dp,
                shape = cardShape
            )
            .background(backgroundColor, cardShape)
            .sketchedBorder(
                color = borderInk,
                strokeWidthDp = 1.8f,
                cornerRadiusDp = borderRadiusDp
            )
    ) {
        when (theme.theme) {
            KitchenTheme.CLASSIC_NOTEBOOK -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-5).dp)
                        .size(width = 44.dp, height = 10.dp)
                        .background(PostItTape, RoundedCornerShape(1.dp))
                )
            }
            KitchenTheme.BISTRO_GOURMET -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .size(width = 56.dp, height = 2.dp)
                        .background(theme.crimsonMarker.copy(alpha = 0.65f))
                )
            }
            KitchenTheme.PASTRY_BAKERY -> {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(theme.crimsonMarker, theme.blueprintNavy, theme.forestGreenMarker).forEach { dotColor ->
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(dotColor.copy(alpha = 0.55f), CircleShape)
                        )
                    }
                }
            }
            KitchenTheme.CHEF_CHALKBOARD -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .size(width = 48.dp, height = 2.5.dp)
                        .background(theme.crimsonMarker.copy(alpha = 0.85f), RoundedCornerShape(1.dp))
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    top = if (theme.theme == KitchenTheme.CLASSIC_NOTEBOOK) 14.dp else 16.dp,
                    bottom = 14.dp
                ),
            content = content
        )
    }
}

/**
 * Theme-adaptive back button:
 * - Classic: circular ink stamp
 * - Bistro: crisp rectangular menu plaque
 * - Bakery: soft glazed macaron circle
 * - Chalkboard: chamfered slate ticket badge
 */
@Composable
fun NotebookBackStamp(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKitchenTheme.current
    val outerRingColor = theme.backStampRing
    val innerDiscColor = theme.backStampDisc
    val arrowTintColor = theme.backStampRing
    val borderColor = theme.charcoalInk
    val (interactionSource, pressScale) = rememberStampPressState()

    val outerShape = theme.backButtonShape
    val innerShape = when (theme.theme) {
        KitchenTheme.CLASSIC_NOTEBOOK, KitchenTheme.PASTRY_BAKERY -> CircleShape
        KitchenTheme.BISTRO_GOURMET -> RoundedCornerShape(3.dp)
        KitchenTheme.CHEF_CHALKBOARD -> CutCornerShape(8.dp)
    }
    val borderRadiusDp = when (theme.theme) {
        KitchenTheme.CLASSIC_NOTEBOOK, KitchenTheme.PASTRY_BAKERY -> 23f
        KitchenTheme.BISTRO_GOURMET -> 4f
        KitchenTheme.CHEF_CHALKBOARD -> 11f
    }

    Box(
        modifier = modifier
            .size(46.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(elevation = 3.dp, shape = outerShape)
            .clip(outerShape)
            .background(outerRingColor, outerShape)
            .sketchedBorder(color = borderColor, strokeWidthDp = 1.6f, cornerRadiusDp = borderRadiusDp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(
                    bounded = true,
                    color = Color.White.copy(alpha = 0.2f)
                ),
                onClick = onClick
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(innerDiscColor, innerShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Atrás",
                tint = arrowTintColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
