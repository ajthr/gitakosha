package org.gitakosha.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.gitakosha.android.R

data class GitaPalette(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val border: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentInk: Color,
    val onAccent: Color,
    val scrim: Color,
)

val LightGitaPalette = GitaPalette(
    dark = false,
    bg = Color(0xFFFAF7F2),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF3EEE5),
    ink = Color(0xFF1F1D1A),
    inkMuted = Color(0xFF5A544C),
    inkSubtle = Color(0xFF7E766B),
    border = Color(0xFFE3DBCE),
    accent = Color(0xFF9A5B13),
    accentSoft = Color(0xFFF5EBD9),
    accentInk = Color(0xFF6E3F09),
    onAccent = Color(0xFFFFFFFF),
    scrim = Color(0x000000),
)

val DarkGitaPalette = GitaPalette(
    dark = true,
    bg = Color(0xFF161411),
    surface = Color(0xFF201D19),
    surfaceAlt = Color(0xFF29251F),
    ink = Color(0xFFF0EADF),
    inkMuted = Color(0xFFC2B9AA),
    inkSubtle = Color(0xFF968C7E),
    border = Color(0xFF3A342B),
    accent = Color(0xFFD89B49),
    accentSoft = Color(0xFF312516),
    accentInk = Color(0xFFF2C278),
    onAccent = Color(0xFF161411),
    scrim = Color(0x000000),
)

val LocalGitaPalette = staticCompositionLocalOf { LightGitaPalette }
val LocalReadingScale = compositionLocalOf { 1f }

object GitaColors {
    val BrandTile = Color(0xFFFAF3E6)
    val BrandSplash = Color(0xFF8B4E0D)
    val BrandGlowTop = Color(0xFFB9771F)
    val BrandGlowBottom = Color(0xFF5E3405)
    val BrandCream = Color(0xFFFFF6E6)
    val BrandCreamMuted = Color(0xFFF3E4C8)
    val BrandRule = Color(0xFFE9C98F)
}

@OptIn(ExperimentalTextApi::class)
object GitaFonts {
    private fun variableFont(resId: Int, weight: Int): Font = Font(
        resId = resId,
        weight = FontWeight(weight),
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

    private fun family(resId: Int): FontFamily = FontFamily(
        variableFont(resId, 400),
        variableFont(resId, 500),
        variableFont(resId, 600),
        variableFont(resId, 700),
    )

    val Inter: FontFamily by lazy { family(R.font.inter) }
    val Crimson: FontFamily by lazy { family(R.font.crimson_pro) }
    val Sanskrit: FontFamily by lazy { family(R.font.noto_serif_devanagari) }
}

fun gitaStyle(
    size: Float,
    color: Color,
    family: FontFamily = GitaFonts.Inter,
    weight: Int = 400,
    lineHeight: Float = 1.3f,
    letterSpacing: Float = 0f,
    textAlign: TextAlign = TextAlign.Start,
): TextStyle = TextStyle(
    color = color,
    fontFamily = family,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = (size * lineHeight).sp,
    letterSpacing = letterSpacing.sp,
    textAlign = textAlign,
)

@Composable
fun GitaText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign ?: style.textAlign,
    )
}

@Composable
fun GitaCard(
    modifier: Modifier = Modifier,
    palette: GitaPalette = LocalGitaPalette.current,
    radius: Dp = 12.dp,
    color: Color = palette.surface,
    borderColor: Color = palette.border,
    railColor: Color? = null,
    railVerticalPadding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val cardModifier = modifier
        .clip(shape)
        .background(color)
        .border(1.dp, borderColor, shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    Box(modifier = cardModifier) {
        if (railColor != null) {
            Box(Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(vertical = railVerticalPadding)
                        .width(3.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(railColor),
                )
            }
        }
        content()
    }
}

@Composable
fun GitaPill(
    text: String,
    modifier: Modifier = Modifier,
    background: Color,
    borderColor: Color,
    textColor: Color,
    fontSize: Float = 11.2f,
    fontWeight: Int = 600,
    lineHeight: Float = 1.25f,
    letterSpacing: Float = 0f,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    radius: Dp = 999.dp,
    minHeight: Dp? = null,
    onClick: (() -> Unit)? = null,
    maxLines: Int = 1,
) {
    val shape = RoundedCornerShape(radius)
    var boxModifier = modifier
        .clip(shape)
        .background(background)
        .border(1.dp, borderColor, shape)
    if (onClick != null) boxModifier = boxModifier.clickable(onClick = onClick)
    boxModifier = boxModifier.padding(contentPadding)
    if (minHeight != null) boxModifier = boxModifier.heightIn(min = minHeight)
    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = gitaStyle(
                size = fontSize,
                color = textColor,
                weight = fontWeight,
                lineHeight = lineHeight,
                letterSpacing = letterSpacing,
            ),
            maxLines = maxLines,
        )
    }
}

@Composable
fun PaneIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    background: Color,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun MenuGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = 2.dp.toPx()
        val start = 0.5.dp.toPx()
        val end = size.width - start
        listOf(0.33f, 0.5f, 0.67f).forEach { fraction ->
            val y = size.height * fraction
            drawLine(color, Offset(start, y), Offset(end, y), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun SearchGlyph(color: Color, strokeWidth: Float = 1.7f, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val sw = strokeWidth.dp.toPx()
        val center = Offset(size.width * 0.40f, size.height * 0.40f)
        drawCircle(color, radius = size.minDimension * 0.28f, center = center, style = Stroke(sw))
        val handleStart = Offset(size.width * 0.61f, size.height * 0.61f)
        val handleEnd = Offset(size.width * 0.86f, size.height * 0.86f)
        drawLine(color, handleStart, handleEnd, sw, cap = StrokeCap.Round)
    }
}

@Composable
fun TuneGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val sw = 1.7.dp.toPx()
        val xs = size.width * 0.10f
        val xe = size.width * 0.90f
        val rows = listOf(0.25f to 0.36f, 0.50f to 0.64f, 0.75f to 0.42f)
        rows.forEach { (yFraction, knobFraction) ->
            val y = size.height * yFraction
            drawLine(color, Offset(xs, y), Offset(xe, y), sw, cap = StrokeCap.Round)
            drawCircle(color, radius = 2.6.dp.toPx(), center = Offset(size.width * knobFraction, y))
        }
    }
}

@Composable
fun ThemeGlyph(dark: Boolean, ink: Color, cut: Color, accentInk: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        if (!dark) {
            drawCircle(ink, radius = 7.2.dp.toPx(), center = Offset(size.width * 0.48f, size.height * 0.52f))
            drawCircle(cut, radius = 6.2.dp.toPx(), center = Offset(size.width * 0.68f, size.height * 0.32f))
        } else {
            val center = Offset(size.width * 0.5f, size.height * 0.52f)
            drawCircle(accentInk, radius = 5.8.dp.toPx(), center = center)
            val inner = 8.0.dp.toPx()
            val outer = 10.8.dp.toPx()
            listOf(
                Offset(0f, -1f),
                Offset(0f, 1f),
                Offset(-1f, 0f),
                Offset(1f, 0f),
            ).forEach { direction ->
                drawLine(
                    color = accentInk,
                    start = Offset(center.x + direction.x * inner, center.y + direction.y * inner),
                    end = Offset(center.x + direction.x * outer, center.y + direction.y * outer),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun BookGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val corner = 1.5.dp.toPx()
        val gap = 2.dp.toPx()
        val width = (size.width - gap) / 2f
        val top = size.height * 0.14f
        val height = size.height * 0.72f
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, top),
            size = androidx.compose.ui.geometry.Size(width, height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(width + gap, top),
            size = androidx.compose.ui.geometry.Size(width, height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner),
        )
    }
}

@Composable
fun GridGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val cell = 6.dp.toPx()
        val gap = 2.dp.toPx()
        val total = cell * 2 + gap
        val startX = (size.width - total) / 2f
        val startY = (size.height - total) / 2f
        for (row in 0..1) for (column in 0..1) {
            drawRoundRect(
                color = color,
                topLeft = Offset(startX + column * (cell + gap), startY + row * (cell + gap)),
                size = androidx.compose.ui.geometry.Size(cell, cell),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()),
            )
        }
    }
}

@Composable
fun GlossaryGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color, radius = 5.6.dp.toPx(), center = center, style = Stroke(1.8.dp.toPx()))
        drawCircle(color, radius = 2.0.dp.toPx(), center = center)
    }
}

@Composable
fun AboutGlyph(color: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(18.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(18.dp)) {
            drawCircle(
                color = color,
                radius = 5.8.dp.toPx(),
                center = Offset(size.width / 2f, size.height / 2f),
                style = Stroke(1.8.dp.toPx()),
            )
        }
        Text(
            text = "i",
            style = gitaStyle(
                size = 10.5f,
                color = color,
                family = GitaFonts.Crimson,
                weight = 700,
                lineHeight = 1.0f,
                textAlign = TextAlign.Center,
            ),
        )
    }
}
