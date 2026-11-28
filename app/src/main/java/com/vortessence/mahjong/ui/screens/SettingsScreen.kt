package com.vortessence.mahjong.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbIncandescent
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.AnimationSpeed
import com.vortessence.mahjong.data.model.DarkMode
import com.vortessence.mahjong.data.model.GameSettings
import com.vortessence.mahjong.data.model.TableSurface
import com.vortessence.mahjong.data.model.TileSet
import com.vortessence.mahjong.ui.components.GroupHeader
import com.vortessence.mahjong.ui.components.MahjongTopBar
import com.vortessence.mahjong.ui.components.MaxListWidth
import com.vortessence.mahjong.ui.components.SupportDialog
import com.vortessence.mahjong.ui.components.groupItemColors
import com.vortessence.mahjong.ui.components.groupItemContainerColor
import com.vortessence.mahjong.ui.components.groupItemShapes
import com.vortessence.mahjong.ui.components.TableSurfacePreview
import com.vortessence.mahjong.ui.components.tiles.TileMaterials
import com.vortessence.mahjong.ui.components.tiles.TileSetPreview
import com.vortessence.mahjong.ui.components.tiles.rememberTileLook

/** Where the text of a list item starts: its padding, the icon and the gap after it. */
private val ItemTextIndent = 56.dp

/** A row in a settings group, given the shape for its place in the group. */
private typealias SettingsItem = @Composable (shapes: ListItemShapes) -> Unit

/**
 * Settings in the style of Android 16 and 17: grouped rows with small gaps between them, rounded
 * at the ends of each group, under a large title that collapses as the page scrolls.
 */
@Composable
fun SettingsScreen(
    settings: GameSettings,
    onSettingsChanged: (GameSettings) -> Unit,
    onBack: () -> Unit,
) {
    var showSupportDialog by remember { mutableStateOf(false) }

    if (showSupportDialog) {
        SupportDialog(onDismiss = { showSupportDialog = false })
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            MahjongTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { paddingValues ->
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .widthIn(max = MaxListWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    // Inside the scrolling content, so the list runs on under the navigation bar
                    .padding(paddingValues)
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                SettingsGroup(
                    title = stringResource(R.string.settings_section_audio),
                    items = buildList {
                        add { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                title = stringResource(R.string.settings_sounds),
                                summary = stringResource(R.string.settings_sounds_summary),
                                checked = settings.soundEnabled,
                                onCheckedChange = { onSettingsChanged(settings.copy(soundEnabled = it)) },
                            )
                        }
                        if (settings.soundEnabled) {
                            add { shapes ->
                                VolumeItem(
                                    shapes = shapes,
                                    labelRes = R.string.settings_sound_volume,
                                    volume = settings.soundVolume,
                                    onVolumeChange = { onSettingsChanged(settings.copy(soundVolume = it)) },
                                )
                            }
                        }
                        add { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.Rounded.MusicNote,
                                title = stringResource(R.string.settings_music),
                                summary = stringResource(R.string.settings_music_summary),
                                checked = settings.musicEnabled,
                                onCheckedChange = { onSettingsChanged(settings.copy(musicEnabled = it)) },
                            )
                        }
                        if (settings.musicEnabled) {
                            add { shapes ->
                                VolumeItem(
                                    shapes = shapes,
                                    labelRes = R.string.settings_music_volume,
                                    volume = settings.musicVolume,
                                    onVolumeChange = { onSettingsChanged(settings.copy(musicVolume = it)) },
                                )
                            }
                        }
                    },
                )

                SettingsGroup(
                    title = stringResource(R.string.settings_section_gameplay),
                    items = listOf(
                        { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.Rounded.Highlight,
                                title = stringResource(R.string.settings_highlight_free),
                                summary = stringResource(R.string.settings_highlight_free_summary),
                                checked = settings.highlightFreeTiles,
                                onCheckedChange = { onSettingsChanged(settings.copy(highlightFreeTiles = it)) },
                            )
                        },
                        { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.Rounded.DoNotDisturbOn,
                                title = stringResource(R.string.settings_warn_dead_ends),
                                summary = stringResource(R.string.settings_warn_dead_ends_summary),
                                checked = settings.warnDeadEnds,
                                onCheckedChange = { onSettingsChanged(settings.copy(warnDeadEnds = it)) },
                            )
                        },
                        { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.Rounded.ZoomOutMap,
                                title = stringResource(R.string.settings_auto_zoom),
                                summary = stringResource(R.string.settings_auto_zoom_summary),
                                checked = settings.autoZoomEnabled,
                                onCheckedChange = { onSettingsChanged(settings.copy(autoZoomEnabled = it)) },
                            )
                        },
                        { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.Rounded.Schedule,
                                title = stringResource(R.string.settings_show_timer),
                                summary = stringResource(R.string.settings_show_timer_summary),
                                checked = settings.showTimer,
                                onCheckedChange = { onSettingsChanged(settings.copy(showTimer = it)) },
                            )
                        },
                        { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.Rounded.Vibration,
                                title = stringResource(R.string.settings_vibration),
                                summary = stringResource(R.string.settings_vibration_summary),
                                checked = settings.vibrationEnabled,
                                onCheckedChange = { onSettingsChanged(settings.copy(vibrationEnabled = it)) },
                            )
                        },
                        { shapes ->
                            CustomItem(shapes) {
                                AnimationSpeedPicker(settings = settings, onSettingsChanged = onSettingsChanged)
                            }
                        },
                    ),
                )

                SettingsGroup(
                    title = stringResource(R.string.settings_section_appearance),
                    items = listOf(
                        { shapes ->
                            CustomItem(shapes) {
                                DarkModePicker(settings = settings, onSettingsChanged = onSettingsChanged)
                            }
                        },
                        { shapes ->
                            CustomItem(shapes) {
                                TableSurfacePicker(settings = settings, onSettingsChanged = onSettingsChanged)
                            }
                        },
                        { shapes ->
                            CustomItem(shapes) {
                                TileSetPicker(settings = settings, onSettingsChanged = onSettingsChanged)
                            }
                        },
                        { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.Rounded.WbIncandescent,
                                title = stringResource(R.string.settings_lamp_lighting),
                                summary = stringResource(R.string.settings_lamp_lighting_summary),
                                checked = settings.lampLightingEnabled,
                                onCheckedChange = { onSettingsChanged(settings.copy(lampLightingEnabled = it)) },
                            )
                        },
                        { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.Rounded.History,
                                title = stringResource(R.string.settings_worn_tiles),
                                summary = stringResource(R.string.settings_worn_tiles_summary),
                                checked = settings.wornTilesEnabled,
                                onCheckedChange = { onSettingsChanged(settings.copy(wornTilesEnabled = it)) },
                            )
                        },
                        { shapes ->
                            SwitchItem(
                                shapes = shapes,
                                icon = Icons.Rounded.Numbers,
                                title = stringResource(R.string.settings_corner_index),
                                summary = stringResource(R.string.settings_corner_index_summary),
                                checked = settings.showCornerIndex,
                                onCheckedChange = { onSettingsChanged(settings.copy(showCornerIndex = it)) },
                            )
                        },
                    ),
                )

                Spacer(modifier = Modifier.height(24.dp))
                SegmentedListItem(
                    onClick = { showSupportDialog = true },
                    shapes = groupItemShapes(index = 0, count = 1),
                    colors = groupItemColors(),
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailingContent = {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    },
                ) {
                    Text(stringResource(R.string.settings_support_row))
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, items: List<SettingsItem>) {
    GroupHeader(title = title)
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        items.forEachIndexed { index, item ->
            item(groupItemShapes(index = index, count = items.size))
        }
    }
}

/** A setting that is on or off. The whole row toggles it, as in the system settings. */
@Composable
private fun SwitchItem(
    shapes: ListItemShapes,
    icon: ImageVector,
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        shapes = shapes,
        colors = groupItemColors(),
        leadingContent = { Icon(imageVector = icon, contentDescription = null) },
        supportingContent = { Text(summary) },
        // Not clickable on its own: the row is the toggle
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    ) {
        Text(title)
    }
}

/** A row with content of its own, such as a picker, in the same shape and colour as the others. */
@Composable
private fun CustomItem(shapes: ListItemShapes, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = shapes.shape,
        color = groupItemContainerColor(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

/**
 * A volume slider under its switch, lined up with the text of the rows. It keeps its own value
 * while dragging, so the round trip through the saved settings cannot make it stutter.
 */
@Composable
private fun VolumeItem(
    shapes: ListItemShapes,
    labelRes: Int,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
) {
    val state = remember { SliderState(value = volume) }
    Surface(
        shape = shapes.shape,
        color = groupItemContainerColor(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = ItemTextIndent, end = 16.dp, top = 12.dp, bottom = 8.dp)) {
            Text(
                text = stringResource(labelRes, (state.value * 100).toInt()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                state = state,
                onValueChange = {
                    state.value = it
                    onVolumeChange(it)
                },
            )
        }
    }
}

@Composable
private fun PickerHeader(title: String, summary: String) {
    Text(text = title, style = MaterialTheme.typography.bodyLarge)
    Text(
        text = summary,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(12.dp))
}

/** Off, slow, normal or fast animations, as a connected button group. */
@Composable
private fun AnimationSpeedPicker(
    settings: GameSettings,
    onSettingsChanged: (GameSettings) -> Unit,
) {
    PickerHeader(
        title = stringResource(R.string.settings_animations),
        summary = stringResource(R.string.settings_animations_summary),
    )

    val speeds = AnimationSpeed.entries
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
    ) {
        speeds.forEachIndexed { index, speed ->
            val selected = speed == settings.animationSpeed
            ToggleButton(
                checked = selected,
                onCheckedChange = { if (!selected) onSettingsChanged(settings.copy(animationSpeed = speed)) },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    speeds.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                // Tighter horizontal padding so all four labels stay on one line on narrow phones
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton }
            ) {
                Text(stringResource(speed.labelRes), maxLines = 1, softWrap = false)
            }
        }
    }
}

/** System, light or dark colours, as a connected button group. */
@Composable
private fun DarkModePicker(
    settings: GameSettings,
    onSettingsChanged: (GameSettings) -> Unit,
) {
    PickerHeader(
        title = stringResource(R.string.settings_dark_mode),
        summary = stringResource(R.string.settings_dark_mode_summary),
    )

    val modes = DarkMode.entries
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
    ) {
        modes.forEachIndexed { index, mode ->
            val selected = mode == settings.darkMode
            ToggleButton(
                checked = selected,
                onCheckedChange = { if (!selected) onSettingsChanged(settings.copy(darkMode = mode)) },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                // The default unselected colour is the same as the row's, which would hide them
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton }
            ) {
                Icon(
                    imageVector = when (mode) {
                        DarkMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                        DarkMode.LIGHT -> Icons.Rounded.LightMode
                        DarkMode.DARK -> Icons.Rounded.DarkMode
                    },
                    contentDescription = null,
                    modifier = Modifier.size(ToggleButtonDefaults.IconSize)
                )
                Spacer(modifier = Modifier.width(ToggleButtonDefaults.IconSpacing))
                Text(stringResource(mode.labelRes), maxLines = 1)
            }
        }
    }
}

/**
 * Table surfaces as miniature tables in a scrolling row, with a few tiles of the chosen set and
 * the lamp when it is on, so the combination can be judged before playing.
 */
@Composable
private fun TableSurfacePicker(
    settings: GameSettings,
    onSettingsChanged: (GameSettings) -> Unit,
) {
    PickerHeader(
        title = stringResource(R.string.settings_table_surface),
        summary = stringResource(R.string.settings_table_surface_summary),
    )

    val tileLook = rememberTileLook(
        set = settings.tileSet,
        colorway = settings.tileColorway,
        worn = settings.wornTilesEnabled,
        preview = true
    )
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = settings.tableSurface.ordinal)
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(TableSurface.entries) { surface ->
            PreviewCard(
                label = stringResource(surface.labelRes),
                isSelected = surface == settings.tableSurface,
                width = 120.dp,
                onClick = { onSettingsChanged(settings.copy(tableSurface = surface)) },
            ) {
                TableSurfacePreview(
                    surface = surface,
                    tileLook = tileLook,
                    lampLighting = settings.lampLightingEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(settings.tableSurface.descriptionRes),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** A selectable card with a preview and a label below it, for the appearance pickers. */
@Composable
private fun PreviewCard(
    label: String,
    isSelected: Boolean,
    width: Dp,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(width)
            .clip(shape)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = shape
            )
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = { if (!isSelected) onClick() }
            )
            .padding(6.dp)
    ) {
        preview()
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

/**
 * Tile sets as small previews in a scrolling row, shown new or worn to match the Worn Tiles
 * setting, followed by the colour variants of the selected set.
 */
@Composable
private fun TileSetPicker(
    settings: GameSettings,
    onSettingsChanged: (GameSettings) -> Unit,
) {
    PickerHeader(
        title = stringResource(R.string.settings_tile_set),
        summary = stringResource(R.string.settings_tile_set_summary),
    )

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = settings.tileSet.ordinal)
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(TileSet.entries) { set ->
            val isSelected = set == settings.tileSet
            PreviewCard(
                label = stringResource(set.labelRes),
                isSelected = isSelected,
                width = 116.dp,
                onClick = { onSettingsChanged(settings.copy(tileSet = set, tileColorway = 0)) },
            ) {
                TileSetPreview(
                    set = set,
                    colorway = if (isSelected) settings.tileColorway else 0,
                    worn = settings.wornTilesEnabled,
                    surface = settings.tableSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(settings.tileSet.descriptionRes),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    val material = TileMaterials.of(settings.tileSet)
    if (material.colorways.size > 1) {
        Spacer(modifier = Modifier.height(8.dp))
        val selectedColorway = settings.tileColorway.takeIf { it in material.colorways.indices } ?: 0
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            material.colorways.forEachIndexed { index, colorway ->
                FilterChip(
                    selected = index == selectedColorway,
                    onClick = { onSettingsChanged(settings.copy(tileColorway = index)) },
                    label = { Text(stringResource(colorway.labelRes)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    }
}
