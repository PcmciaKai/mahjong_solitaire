package com.vortessence.mahjong.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.ui.theme.TomorrowMedium

/*
 * The pieces shared by the list screens (levels, constellations, statistics and settings), in the
 * style of the Android 16 and 17 system settings: a large title that collapses as the page scrolls,
 * and rows in groups with small gaps between them, rounded at the ends of each group.
 */

/** Lists are capped at this width on tablets, centred, like the system settings. */
val MaxListWidth = 720.dp

/**
 * Large page title with a back arrow, collapsing into the bar as [scrollBehavior] scrolls. On a
 * wide screen it is as wide as the list below and centred with it, so the title lines up with the
 * content instead of sitting at the far edge.
 */
@Composable
fun MahjongTopBar(
    title: String,
    onBack: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val background = MaterialTheme.colorScheme.background
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxWidth()
            .background(background),
    ) {
        TopBar(title = title, onBack = onBack, scrollBehavior = scrollBehavior)
    }
}

@Composable
private fun TopBar(
    title: String,
    onBack: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val background = MaterialTheme.colorScheme.background
    LargeFlexibleTopAppBar(
        modifier = Modifier.widthIn(max = MaxListWidth),
        title = { Text(text = title, fontFamily = TomorrowMedium) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = background,
            scrolledContainerColor = background,
        ),
        scrollBehavior = scrollBehavior,
    )
}

/** The title above a group of rows, with optional content at its end (such as stars). */
@Composable
fun GroupHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * The shape for a row's place in its group. A selected or switched-on row keeps its shape: in
 * these lists, state is shown by the row's content, not by reshaping the whole row.
 */
@Composable
fun groupItemShapes(index: Int, count: Int): ListItemShapes {
    val base = ListItemDefaults.segmentedShapes(index = index, count = count)
    return remember(base) { base.copy(selectedShape = base.shape) }
}

/** Rows a step lighter than the page, in either theme. */
@Composable
fun groupItemContainerColor(): Color {
    val colors = MaterialTheme.colorScheme
    return if (colors.background.luminance() > 0.5f) colors.surfaceBright else colors.surfaceContainer
}

/** Row colours that stay the same when a row is selected or switched on. */
@Composable
fun groupItemColors(): ListItemColors {
    val colors = MaterialTheme.colorScheme
    val container = groupItemContainerColor()
    return ListItemDefaults.segmentedColors(
        containerColor = container,
        leadingContentColor = colors.onSurfaceVariant,
        selectedContainerColor = container,
        selectedContentColor = colors.onSurface,
        selectedLeadingContentColor = colors.onSurfaceVariant,
        selectedTrailingContentColor = colors.onSurfaceVariant,
        selectedSupportingContentColor = colors.onSurfaceVariant,
    )
}
