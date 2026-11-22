package com.vortessence.mahjong.ui.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vortessence.mahjong.data.model.DarkMode
import com.vortessence.mahjong.ui.components.tileset.MahjongTiles
import com.vortessence.mahjong.ui.components.tileset.`03RedDragon`
import com.vortessence.mahjong.ui.screens.FitWidthText
import com.vortessence.mahjong.ui.theme.MahjongTheme
import com.vortessence.mahjong.ui.theme.TomorrowBold

/*
 * Design concepts for the main menu, for comparing in the preview pane only. None of this is
 * used by the app.
 *
 *  1. Cinnabar poster: the top of the screen is a field of red with a curved lower edge, the title
 *     in beige on it and the dragon as a darker red watermark inside it.
 *  2. Seal: a red name seal with the 中 cut out, stamped at an angle at the end of the title.
 *  3. Vertical title: "MAHJONG" huge along the edge, a cropped dragon in charcoal ink opposite.
 *  1+2. The poster with a beige seal sitting on its curved edge.
 */

private val Dragon: ImageVector get() = MahjongTiles.`03RedDragon`

@Composable
private fun isDark() = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** The poster's red: the dragon's cinnabar, or its deep red at night. */
@Composable
private fun posterRed() = if (isDark()) Color(0xFF7A2A27) else MaterialTheme.colorScheme.primary

/** A darker red for the dragon inside the poster field. */
@Composable
private fun posterInk() = if (isDark()) Color(0xFF66221F) else Color(0xFFA33333)

/** The bottom of the poster field: a wide, gentle downward curve. */
private val PosterShape = GenericShape { size, _ ->
    val curve = size.height * 0.09f
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - curve)
    quadraticTo(size.width / 2f, size.height + curve, 0f, size.height - curve)
    close()
}

// region Concept 1: Cinnabar poster

@Composable
private fun PosterMenu(withSeal: Boolean) {
    val colors = MaterialTheme.colorScheme
    val beige = Color(0xFFF4EFEA)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.58f)
                .clip(PosterShape)
                .background(posterRed()),
        ) {
            Image(
                imageVector = Dragon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(posterInk()),
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = 90.dp, y = 30.dp),
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .statusBarsPadding()
                    .padding(horizontal = 28.dp)
                    .offset(y = (-10).dp),
            ) {
                Title(color = beige)
            }
        }
        if (withSeal) {
            // Straddles the curve, half on the red and half on the beige
            Seal(
                size = 96.dp,
                background = beige,
                ink = posterRed(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 36.dp)
                    .offset(y = 450.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 28.dp, vertical = 28.dp),
        ) {
            Actions(
                playContainer = colors.inverseSurface,
                playContent = colors.inverseOnSurface,
                cardContainer = if (isDark()) colors.surfaceContainerHigh else colors.surfaceBright,
                cardContent = colors.onSurface,
            )
        }
    }
}

// endregion

// region Concept 2: Seal

@Composable
private fun SealMenu() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Image(
            imageVector = Dragon,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(colors.onBackground.copy(alpha = if (isDark()) 0.06f else 0.11f)),
            modifier = Modifier
                .fillMaxSize()
                .offset(x = 80.dp, y = 60.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(modifier = Modifier.padding(top = 70.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Title(color = colors.onBackground)
                }
                Seal(
                    size = 92.dp,
                    background = colors.primary,
                    ink = colors.background,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 8.dp, y = 62.dp),
                )
            }
            Actions(
                playContainer = colors.primary,
                playContent = colors.onPrimary,
                cardContainer = colors.inverseSurface,
                cardContent = colors.inverseOnSurface,
            )
        }
    }
}

// endregion

// region Concept 3: Vertical title

@Composable
private fun VerticalMenu() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // The dragon in full-strength ink, cropped at the top end
        Image(
            imageVector = Dragon,
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.primary),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(300.dp, 420.dp)
                .offset(x = 70.dp, y = (-40).dp),
        )
        VerticalText(
            text = "MAHJONG",
            style = TextStyle(
                fontFamily = TomorrowBold,
                fontWeight = FontWeight.Bold,
                fontSize = 150.sp,
                letterSpacing = 4.sp,
                color = colors.onBackground,
            ),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-14).dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .width(250.dp)
                .padding(end = 24.dp, bottom = 28.dp),
        ) {
            Text(
                text = "SOLITAIRE",
                maxLines = 1,
                style = TextStyle(
                    fontFamily = TomorrowBold,
                    fontSize = 24.sp,
                    letterSpacing = 6.sp,
                    color = colors.onBackground,
                ),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Actions(
                playContainer = colors.primary,
                playContent = colors.onPrimary,
                cardContainer = colors.inverseSurface,
                cardContent = colors.inverseOnSurface,
                narrow = true,
            )
        }
    }
}

/** Text turned to read upwards, taking up the space of its turned size. */
@Composable
private fun VerticalText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = style,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.layout { measurable, _ ->
            val placeable = measurable.measure(Constraints())
            layout(placeable.height, placeable.width) {
                placeable.placeWithLayer(
                    x = (placeable.height - placeable.width) / 2,
                    y = (placeable.width - placeable.height) / 2,
                ) { rotationZ = -90f }
            }
        },
    )
}

// endregion

// region Shared pieces

@Composable
private fun Title(color: Color) {
    FitWidthText(
        text = "Mahjong",
        fontFamily = TomorrowBold,
        color = color,
        letterSpacing = 2.sp,
    )
    FitWidthText(
        text = "Solitaire",
        fontFamily = TomorrowBold,
        color = color,
        letterSpacing = 2.sp,
        maxWidthFraction = 0.70f,
        modifier = Modifier.offset(y = (-16).dp),
    )
}

/**
 * A name seal: a square of [background] with a thin inner border and the 中 in [ink], stamped
 * at a slight angle.
 */
@Composable
private fun Seal(size: Dp, background: Color, ink: Color, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .rotate(-8f)
            .size(size)
            .background(background, RoundedCornerShape(size * 0.08f))
            .padding(size * 0.07f)
            .border(BorderStroke(size * 0.03f, ink), RoundedCornerShape(size * 0.05f))
            .clip(RoundedCornerShape(size * 0.05f)),
    ) {
        // The artwork has wide margins around the character: enlarge it to fill the seal
        Image(
            imageVector = Dragon,
            contentDescription = null,
            colorFilter = ColorFilter.tint(ink),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.3f
                    scaleY = 1.3f
                },
        )
    }
}

@Composable
private fun Actions(
    playContainer: Color,
    playContent: Color,
    cardContainer: Color,
    cardContent: Color,
    narrow: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val height = if (narrow) 48.dp else 56.dp
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = cardContainer,
            contentColor = cardContent,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Continue Game", style = MaterialTheme.typography.labelLarge, color = cardContent.copy(alpha = 0.7f))
                    Text(
                        if (narrow) "Celadon Hourglass" else "Level 6: Celadon Hourglass",
                        style = if (narrow) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                    Text("32 tiles remaining", style = MaterialTheme.typography.bodySmall, color = cardContent.copy(alpha = 0.7f))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .background(colors.primary, CircleShape),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.onPrimary)
                }
            }
        }
        Button(
            onClick = {},
            colors = ButtonDefaults.buttonColors(containerColor = playContainer, contentColor = playContent),
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
        ) { Text("Play Levels", style = MaterialTheme.typography.titleMedium) }
        OutlinedButton(
            onClick = {},
            border = BorderStroke(1.5.dp, colors.outline),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface, contentColor = colors.onSurface),
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
        ) { Text("Choose Constellation", style = MaterialTheme.typography.titleMedium, maxLines = 1) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallButton(Icons.Rounded.BarChart, "Statistics", height, narrow, Modifier.weight(1f))
            SmallButton(Icons.Rounded.Settings, "Settings", height, narrow, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SmallButton(icon: ImageVector, text: String, height: Dp, narrow: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = {},
        border = BorderStroke(1.5.dp, colors.outline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface, contentColor = colors.onSurface),
        modifier = modifier.height(height),
    ) {
        // In a narrow column, the icon alone; the label would not fit
        Icon(icon, contentDescription = text, modifier = Modifier.size(20.dp))
        if (!narrow) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
    }
}

// endregion

// region Previews

@Preview(name = "1 · Cinnabar poster", widthDp = 412, heightDp = 915)
@Composable
fun ConceptPosterPreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) { PosterMenu(withSeal = false) }
}

@Preview(name = "2 · Seal", widthDp = 412, heightDp = 915)
@Composable
fun ConceptSealPreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) { SealMenu() }
}

@Preview(name = "3 · Vertical title", widthDp = 412, heightDp = 915)
@Composable
fun ConceptVerticalPreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) { VerticalMenu() }
}

@Preview(name = "1+2 · Poster with seal", widthDp = 412, heightDp = 915)
@Composable
fun ConceptPosterSealPreview() {
    MahjongTheme(darkMode = DarkMode.LIGHT) { PosterMenu(withSeal = true) }
}

@Preview(name = "1 · Cinnabar poster, dark", widthDp = 412, heightDp = 915)
@Composable
fun ConceptPosterDarkPreview() {
    MahjongTheme(darkMode = DarkMode.DARK) { PosterMenu(withSeal = false) }
}

@Preview(name = "1+2 · Poster with seal, dark", widthDp = 412, heightDp = 915)
@Composable
fun ConceptPosterSealDarkPreview() {
    MahjongTheme(darkMode = DarkMode.DARK) { PosterMenu(withSeal = true) }
}

// endregion
