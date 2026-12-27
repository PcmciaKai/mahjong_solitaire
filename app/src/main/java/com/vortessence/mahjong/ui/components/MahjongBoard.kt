package com.vortessence.mahjong.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.vortessence.mahjong.R
import com.vortessence.mahjong.data.model.BoardTile
import com.vortessence.mahjong.data.model.GameSettings
import com.vortessence.mahjong.data.model.GameState
import com.vortessence.mahjong.data.model.TableSurface
import com.vortessence.mahjong.data.model.Tile
import com.vortessence.mahjong.data.model.TileSuit
import com.vortessence.mahjong.engine.BoardSolvabilityGenerator
import com.vortessence.mahjong.ui.components.tiles.TileLook
import com.vortessence.mahjong.ui.components.tiles.rememberTileLook
import com.vortessence.mahjong.ui.theme.GoldHighlight
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/**
 * Painter's Algorithm order for tiles:
 * 1. Layer Z ascending (bottom layer first, apex layer last)
 * 2. X + Y ascending: a tile's depth edge extends right and down, so any tile overlapping it from
 *    the east or south must be drawn later. Tiles are 2x2 grid units, so such a neighbor always has
 *    a strictly larger X + Y, even on half-offset rows/columns where plain X-then-Y ordering fails.
 * 3. X ascending as a tie-breaker for diagonal neighbors that only touch at a corner
 */
private val TileDrawOrder: Comparator<BoardTile> =
    compareBy<BoardTile> { it.z }
        .thenBy { it.x + it.y }
        .thenBy { it.x }

/** Limits for the player's own pinch zoom, on top of the automatic board scaling. */
private const val MIN_USER_ZOOM = 1f
private const val MAX_USER_ZOOM = 4f

/** Default space between the board and the edges of its area. */
private val BOARD_MARGIN = 28.dp

/** Space kept free around the tiles, in pixels, for each edge of the board's area. */
internal data class BoardPadding(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Automatic zoom as tiles are cleared: at most this much closer than the full board, and never
 * so close that fewer than this many tiles fit across the shorter side of the screen.
 */
private const val AUTO_ZOOM_MAX_FACTOR = 1.5f
private const val AUTO_ZOOM_MIN_TILES_ACROSS = 8f

/**
 * The match animation: tiles rise, rush together and collide, then vanish. The sound and haptic
 * are timed to the collision, so they follow these values.
 */
private const val MATCH_ANIMATION_MS = 600
private const val MATCH_LIFT_END = 0.25f
private const val MATCH_IMPACT = 0.70f

/** An undone pair flying back to its places: the match animation played backwards, quicker. */
private const val UNDO_ANIMATION_MS = 420

/** Automatic camera zoom/pan transition duration at normal animation speed. */
private const val ZOOM_ANIMATION_MS = 500

/** How far the hint's glow reaches beyond its tile, per tile width, with room to spare. */
private const val HINT_GLOW_REACH = 0.15f

/** Starts the sound this much before the collision, to make up for audio output latency. */
private const val MATCH_SOUND_LEAD_MS = 15L

/** Ignores the system animator duration scale; the in-app animation speed setting controls timing. */
private object UnscaledMotion : MotionDurationScale {
    override val scaleFactor: Float = 1f
}

private class SmashAnimationItem(
    val id: String,
    val tile1: BoardTile,
    val tile2: BoardTile,
    val animatable: Animatable<Float, AnimationVector1D>,
    // An undone pair: runs from 1 back to 0, its tiles already back on the board
    val reverse: Boolean = false,
) {
    var job: Job? = null
    fun involves(tileId: Int): Boolean = (tile1.id == tileId) || (tile2.id == tileId)
}

private data class SmashFrame(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val scale: Float,
    val alpha: Float,
    val impactFraction: Float
)

@Composable
fun MahjongBoard(
    gameState: GameState,
    modifier: Modifier = Modifier,
    settings: GameSettings = GameSettings(),
    highlightedTileIds: Set<Int> = emptySet(),
    // The pair that led into a dead end, after going back to before it
    deadEndTileIds: Set<Int> = emptySet(),
    // The table fills the whole area; only the tiles keep clear of this padding, so controls can
    // float over the table's edges without covering any tiles
    contentPadding: PaddingValues = PaddingValues(BOARD_MARGIN),
    onTileClick: (Int) -> Unit,
    onTileMatch: () -> Unit = {},
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val paddingPx = with(density) {
        BoardPadding(
            left = contentPadding.calculateLeftPadding(layoutDirection).toPx(),
            top = contentPadding.calculateTopPadding().toPx(),
            right = contentPadding.calculateRightPadding(layoutDirection).toPx(),
            bottom = contentPadding.calculateBottomPadding().toPx(),
        )
    }

    // Hint pulse animation
    val hintPulse = remember { Animatable(0f) }
    LaunchedEffect(gameState.hintPair, settings.animationsEnabled) {
        if (gameState.hintPair != null) {
            if (settings.animationsEnabled) {
                hintPulse.animateTo(
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(600, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            } else {
                hintPulse.snapTo(1f)
            }
        } else {
            hintPulse.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            // Zoomed-in tiles must not spill over any surrounding UI
            .clipToBounds()
    ) {
        val canvasW = constraints.maxWidth.toFloat()
        val canvasH = constraints.maxHeight.toFloat()

        if (constraints.hasBoundedWidth && constraints.hasBoundedHeight &&
            (canvasW > 0f) && (canvasH > 0f) && gameState.tiles.isNotEmpty()
        ) {
            key(gameState.constellation.id) {
                BoardContent(
                    gameState = gameState,
                    settings = settings,
                    highlightedTileIds = highlightedTileIds,
                    deadEndTileIds = deadEndTileIds,
                    onTileClick = onTileClick,
                    onTileMatch = onTileMatch,
                    canvasW = canvasW,
                    canvasH = canvasH,
                    paddingPx = paddingPx,
                    density = density,
                    // The view model clears this again once the flash is over
                    blockedFlashId = gameState.blockedTileId,
                    hintPulse = { hintPulse.value }
                )
            }
        }
    }
}

@Composable
private fun BoardContent(
    gameState: GameState,
    settings: GameSettings,
    highlightedTileIds: Set<Int>,
    deadEndTileIds: Set<Int>,
    onTileClick: (Int) -> Unit,
    onTileMatch: () -> Unit = {},
    canvasW: Float,
    canvasH: Float,
    paddingPx: BoardPadding,
    density: Density,
    blockedFlashId: Int?,
    hintPulse: () -> Float
) {
    val context = LocalContext.current

    // Keep the tiles clear of the mat's stitched/framed border on every side, even when the
    // caller's contentPadding is smaller (e.g. on large screens or on the card table's wide rail).
    val effectivePadding = remember(paddingPx, settings.tableSurface, canvasW, canvasH) {
        effectiveBoardPadding(paddingPx, settings.tableSurface, canvasW, canvasH)
    }

    // Base transform: unzoomed full layout bounds
    val baseTransform = remember(gameState.tiles.size, canvasW, canvasH, effectivePadding) {
        computeBoardTransform(
            tiles = gameState.tiles,
            availableWidth = canvasW,
            availableHeight = canvasH,
            paddingPx = effectivePadding
        )
    }

    // Target transform: shrinks/zooms in on remaining active tiles when autoZoomEnabled is true
    val targetTransform = remember(
        gameState.tiles,
        canvasW,
        canvasH,
        effectivePadding,
        settings.autoZoomEnabled,
        baseTransform
    ) {
        if (settings.autoZoomEnabled) {
            val activeTiles = gameState.tiles.filter { !it.isRemoved }
            if (activeTiles.isNotEmpty()) {
                computeBoardTransform(
                    tiles = activeTiles,
                    availableWidth = canvasW,
                    availableHeight = canvasH,
                    paddingPx = effectivePadding,
                    maxZoomFactor = AUTO_ZOOM_MAX_FACTOR,
                    baseUnitX = baseTransform.unitX,
                    // Never larger than about AUTO_ZOOM_MIN_TILES_ACROSS tiles across the short side
                    // of the screen, unless the full board already shows them bigger
                    maxUnitX = max(
                        baseTransform.unitX,
                        min(canvasW, canvasH) / (2f * AUTO_ZOOM_MIN_TILES_ACROSS)
                    )
                )
            } else {
                baseTransform
            }
        } else {
            baseTransform
        }
    }

    // While the player is zoomed in, the automatic camera stays where it was so the board doesn't
    // shift under their fingers. Once they zoom back out, it catches up with the remaining tiles.
    // A window layout change (size, insets, toolbar) or surface change resets manual zoom so the
    // board cleanly re-fits the mat.
    var frozenCamera by remember(canvasW, canvasH, settings.tableSurface, effectivePadding) {
        mutableStateOf<BoardTransform?>(null)
    }
    val cameraTarget = frozenCamera ?: targetTransform

    val zoomAnimSpec = if (settings.animationsEnabled) {
        tween<Float>(
            durationMillis = settings.animationSpeed.scaleDuration(ZOOM_ANIMATION_MS),
            easing = FastOutSlowInEasing,
        )
    } else {
        snap()
    }

    // The camera's animated values are only read in layer and draw blocks and in gesture handlers,
    // never during composition, so its animation neither recomposes the board nor redraws the
    // tiles: they are drawn once, where the camera is heading, and their layer takes that drawing
    // to wherever the camera is on each frame, just like for the player's own zoom below.
    // Keyed on canvas size and surface so layout or surface changes snap straight to the new
    // playable area instead of gliding from coordinates of the previous geometry.
    val animatedUnitX = remember(canvasW, canvasH, settings.tableSurface) { Animatable(cameraTarget.unitX) }
    val animatedStartX = remember(canvasW, canvasH, settings.tableSurface) { Animatable(cameraTarget.startX) }
    val animatedStartY = remember(canvasW, canvasH, settings.tableSurface) { Animatable(cameraTarget.startY) }
    LaunchedEffect(
        canvasW,
        canvasH,
        settings.tableSurface,
        cameraTarget,
        frozenCamera != null,
        settings.animationsEnabled,
        settings.animationSpeed,
    ) {
        if (frozenCamera != null || !settings.animationsEnabled) {
            if (animatedUnitX.value != cameraTarget.unitX) animatedUnitX.snapTo(cameraTarget.unitX)
            if (animatedStartX.value != cameraTarget.startX) animatedStartX.snapTo(cameraTarget.startX)
            if (animatedStartY.value != cameraTarget.startY) animatedStartY.snapTo(cameraTarget.startY)
        } else {
            if (animatedUnitX.value != cameraTarget.unitX) {
                launch { animatedUnitX.animateTo(cameraTarget.unitX, zoomAnimSpec) }
            }
            if (animatedStartX.value != cameraTarget.startX) {
                launch { animatedStartX.animateTo(cameraTarget.startX, zoomAnimSpec) }
            }
            if (animatedStartY.value != cameraTarget.startY) {
                launch { animatedStartY.animateTo(cameraTarget.startY, zoomAnimSpec) }
            }
        }
    }
    // Where the automatic camera is right now, before the player's own zoom is applied
    val liveCamera = {
        BoardTransform.of(
            unitX = animatedUnitX.value,
            startX = animatedStartX.value,
            startY = animatedStartY.value
        )
    }

    // Pinch-to-zoom and panning by the player. Resets whenever a new board is dealt, the
    // window layout changes, or the table surface changes.
    //
    // The live zoom is only read in gesture handlers and layer blocks, never during composition,
    // so a pinch neither recomposes the board nor redraws its tiles: the tiles stay drawn at the
    // zoom where the last gesture ended (the "baked" zoom), and their layer scales and moves that
    // drawing to the live zoom. Once the fingers lift, the baked zoom catches up and the tiles are
    // drawn once more, at full quality for their new size.
    var userScale by remember(canvasW, canvasH, settings.tableSurface, effectivePadding) {
        mutableFloatStateOf(MIN_USER_ZOOM)
    }
    var userOffset by remember(canvasW, canvasH, settings.tableSurface, effectivePadding) {
        mutableStateOf(Offset.Zero)
    }
    var bakedScale by remember(canvasW, canvasH, settings.tableSurface, effectivePadding) {
        mutableFloatStateOf(MIN_USER_ZOOM)
    }
    var bakedOffset by remember(canvasW, canvasH, settings.tableSurface, effectivePadding) {
        mutableStateOf(Offset.Zero)
    }
    val canvasCenter = Offset(canvasW / 2f, canvasH / 2f)

    // Everything on screen right now: the automatic camera with the player's zoom on top
    val liveTransform = { liveCamera().zoomed(scale = userScale, offset = userOffset, pivot = canvasCenter) }
    // What the tiles are drawn with: where the camera is heading, at the baked zoom. The tile
    // layer takes this drawing to liveTransform.
    val bakedTransform = cameraTarget.zoomed(scale = bakedScale, offset = bakedOffset, pivot = canvasCenter)

    // Lamp lighting and the tile set's look
    val lighting = settings.lampLightingEnabled
    val tileLook = rememberTileLook(
        set = settings.tileSet,
        colorway = settings.tileColorway,
        worn = settings.wornTilesEnabled,
    )
    val boardLighting = remember(canvasW, canvasH) { BoardLighting(canvasW, canvasH) }
    // The lamp hangs over the table, above the full board: wherever the automatic camera or the
    // player's zoom take the board, its light, the tiles' reflection and their shadows go along,
    // so nothing jumps when an animation ends or fingers lift. While the whole board is in view,
    // it is right over the screen. The tiles are drawn at bakedTransform, so they see it there.
    val screenLamp = Lamp.spot(Size(canvasW, canvasH))
    val tileLamp = lampOver(screenLamp, base = baseTransform, board = bakedTransform)

    // Matched pairs smashing into each other, and undone pairs flying back to their places.
    // They run in a scope of their own: one started by a quick next move must still finish,
    // rather than being cut off mid-air along with the effect that started it.
    val animationScope = rememberCoroutineScope()
    var activeSmashes by remember { mutableStateOf<List<SmashAnimationItem>>(emptyList()) }
    var prevHistory by remember { mutableStateOf(gameState.moveHistory) }
    val latestOnTileMatch by rememberUpdatedState(onTileMatch)

    fun cancelSmashes(predicate: (SmashAnimationItem) -> Boolean) {
        val toCancel = activeSmashes.filter(predicate)
        if (toCancel.isEmpty()) return
        toCancel.forEach { it.job?.cancel() }
        val cancelledIds = toCancel.mapTo(mutableSetOf()) { it.id }
        activeSmashes = activeSmashes.filter { it.id !in cancelledIds }
    }

    fun removeSmash(id: String) {
        if (activeSmashes.any { it.id == id }) {
            activeSmashes = activeSmashes.filter { it.id != id }
        }
    }

    // Selecting or tapping a blocked tile that is still flying back from an undo settles that pair right away
    LaunchedEffect(gameState.selectedTileId, blockedFlashId) {
        val tileId = gameState.selectedTileId ?: blockedFlashId ?: return@LaunchedEffect
        cancelSmashes { it.reverse && it.involves(tileId) }
    }

    LaunchedEffect(gameState.moveHistory, settings.animationsEnabled) {
        val history = gameState.moveHistory
        val currentCount = history.size
        val prevMoveCount = prevHistory.size
        if (!settings.animationsEnabled) {
            cancelSmashes { true }
            prevHistory = history
            return@LaunchedEffect
        }
        val animationSpeed = settings.animationSpeed
        // Exactly the last move taken back, not e.g. a new game
        val undoneMove = prevHistory.lastOrNull()
            ?.takeIf { currentCount == prevMoveCount - 1 && history == prevHistory.subList(0, currentCount) }
        if (currentCount > prevMoveCount && history.subList(0, prevMoveCount) == prevHistory) {
            val matchDurationMs = animationSpeed.scaleDuration(MATCH_ANIMATION_MS)
            val soundDelayMs = ((matchDurationMs * MATCH_IMPACT).toLong() - MATCH_SOUND_LEAD_MS).coerceAtLeast(0L)
            for (move in history.subList(prevMoveCount, currentCount)) {
                val t1 = gameState.tiles.firstOrNull { it.id == move.tileId1 }
                val t2 = gameState.tiles.firstOrNull { it.id == move.tileId2 }
                if (t1 != null && t2 != null) {
                    // If either matched tile was still flying back from an undo, settle it first
                    cancelSmashes { it.reverse && (it.involves(t1.id) || it.involves(t2.id)) }
                    val animId = "${t1.id}_${t2.id}_${System.nanoTime()}"
                    val smashItem = SmashAnimationItem(
                        id = animId,
                        tile1 = t1,
                        tile2 = t2,
                        animatable = Animatable(0f)
                    )
                    activeSmashes += smashItem
                    smashItem.job = animationScope.launch {
                        try {
                            // Sound and animation share this job, so undoing cancels both
                            launch {
                                delay(soundDelayMs.milliseconds)
                                latestOnTileMatch()
                            }
                            // Pinned to 1x so the collision stays in sync with the delayed sound/haptic
                            withContext(UnscaledMotion) {
                                smashItem.animatable.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = matchDurationMs, easing = LinearEasing)
                                )
                            }
                        } finally {
                            removeSmash(animId)
                        }
                    }
                }
            }
        } else if (currentCount < prevMoveCount) {
            if (undoneMove != null) {
                // Only the undone pair's outgoing animation needs to stop; earlier ones can finish
                cancelSmashes { !it.reverse && (it.involves(undoneMove.tileId1) || it.involves(undoneMove.tileId2)) }
                val t1 = gameState.tiles.firstOrNull { it.id == undoneMove.tileId1 && !it.isRemoved }
                val t2 = gameState.tiles.firstOrNull { it.id == undoneMove.tileId2 && !it.isRemoved }
                if (t1 != null && t2 != null) {
                    val undoDurationMs = animationSpeed.scaleDuration(UNDO_ANIMATION_MS)
                    val animId = "undo_${t1.id}_${t2.id}_${System.nanoTime()}"
                    val item = SmashAnimationItem(
                        id = animId,
                        tile1 = t1,
                        tile2 = t2,
                        animatable = Animatable(1f),
                        reverse = true,
                    )
                    activeSmashes += item
                    item.job = animationScope.launch {
                        try {
                            withContext(UnscaledMotion) {
                                item.animatable.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = undoDurationMs, easing = LinearEasing)
                                )
                            }
                        } finally {
                            removeSmash(animId)
                        }
                    }
                }
            } else {
                // Several moves taken back at once (e.g. by a reshuffle): cancel in-flight animations
                cancelSmashes { true }
            }
        } else if (history != prevHistory) {
            cancelSmashes { true }
        }
        prevHistory = history
    }
    // Tiles flying back are only drawn in place once they have landed
    val returningTileIds = remember(activeSmashes) {
        activeSmashes.filter { it.reverse }.flatMap { listOf(it.tile1.id, it.tile2.id) }.toSet()
    }

    // Read the latest values inside the gesture detector so it is not restarted on every
    // zoom animation frame (which would drop in-flight taps)
    val latestTiles by rememberUpdatedState(gameState.tiles)
    val latestOnTileClick by rememberUpdatedState(onTileClick)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(canvasW, canvasH, settings.tableSurface, effectivePadding) {
                // Only take over single-finger drags while actually zoomed in; at 1x, only a
                // two-finger pinch starts a transform so slightly wobbly taps are never cancelled.
                detectBoardTransformGestures(
                    canSingleFingerPan = { userScale > MIN_USER_ZOOM },
                ) { centroid, pan, zoom ->
                    val oldScale = userScale
                    val newScale = (oldScale * zoom).coerceIn(MIN_USER_ZOOM, MAX_USER_ZOOM)
                    // Keep the board point under the fingers in place while zooming
                    val newOffset = centroid + pan - canvasCenter -
                        (centroid - canvasCenter - userOffset) * (newScale / oldScale)
                    // Never pan further than the zoomed-in board reaches
                    val maxX = canvasW * (newScale - 1f) / 2f
                    val maxY = canvasH * (newScale - 1f) / 2f
                    if (newScale > MIN_USER_ZOOM) {
                        // Stop the camera where it is right now, even mid-animation
                        if (frozenCamera == null) frozenCamera = liveCamera()
                    } else {
                        frozenCamera = null
                    }
                    userScale = newScale
                    userOffset = Offset(
                        newOffset.x.coerceIn(-maxX, maxX),
                        newOffset.y.coerceIn(-maxY, maxY)
                    )
                }
            }
            .pointerInput(canvasW, canvasH, settings.tableSurface, effectivePadding) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                    up.consume()
                    // What is on screen right now, including the player's zoom
                    val transform = liveTransform()
                    val tiles = latestTiles
                    val upTile = findTappedTileId(up.position.x, up.position.y, tiles, transform)
                    val downTile = findTappedTileId(down.position.x, down.position.y, tiles, transform)
                    // Allow a thumb to roll slightly on a tile, while ignoring long drags across
                    // the unzoomed board that end up over a different tile
                    val maxTapDrift = max(viewConfiguration.touchSlop * 2f, transform.tileWidth * 0.5f)
                    val draggedFar = (up.position - down.position).getDistance() > maxTapDrift
                    if (upTile != null && (!draggedFar || upTile == downTile)) {
                        latestOnTileClick(upTile)
                    }
                }
            }
            .pointerInput(canvasW, canvasH, settings.tableSurface, effectivePadding) {
                // Once the last finger lifts, the tiles are drawn again at the zoom the player
                // ended up with. Only watches, so it never takes events from the other detectors.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                    } while (event.changes.any { it.pressed })
                    bakedScale = userScale
                    bakedOffset = userOffset
                }
            }
    ) {
        // The table has its own canvas, which only reads the surface setting: it is recorded once
        // and then replayed, instead of being redrawn on every animation frame of the tiles.
        //
        // It moves and zooms together with the board, through its layer's transform, as if the
        // camera came closer to the mat: when edge tiles are cleared and the board zooms in, the
        // mat's edges slide out of view with them.
        val tableSurface = settings.tableSurface
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // The camera and the player's zoom are read here, so they only update this layer
                    val current = liveTransform()
                    val tableScale = current.scaleFrom(baseTransform)
                    // Where the base layout's origin ends up: tiles map from base to current as
                    // current = base * scale + offset
                    val tableOffsetX = current.startX - (baseTransform.startX * tableScale)
                    val tableOffsetY = current.startY - (baseTransform.startY * tableScale)
                    // Never zoom out past the full mat, and never pan past its edges, so no empty
                    // space shows around it (near the edges the mat moves a little less than the tiles)
                    val scale = tableScale.coerceAtLeast(1f)
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                    translationX = tableOffsetX.coerceIn(canvasW * (1f - scale), 0f)
                    translationY = tableOffsetY.coerceIn(canvasH * (1f - scale), 0f)
                }
        ) {
            TableSurfaceRenderer.drawTableSurface(
                scope = this,
                surface = tableSurface,
                width = size.width,
                height = size.height,
                context = context,
            )
        }

        // Takes the tiles from where they were drawn (bakedTransform) to where the camera and the
        // player's zoom have them right now, and does nothing once both have settled. Every tile
        // position and size scales by the same factor, so screen points map as live = baked * k + t.
        val tileLayer: GraphicsLayerScope.() -> Unit = {
            val live = liveTransform()
            val k = live.scaleFrom(bakedTransform)
            transformOrigin = TransformOrigin(0f, 0f)
            scaleX = k
            scaleY = k
            translationX = live.startX - (bakedTransform.startX * k)
            translationY = live.startY - (bakedTransform.startY * k)
        }

        // The board is split over canvases that redraw independently: the resting tiles only when
        // the game changes, and the cheap animated parts (hint glow, selected and matched tiles)
        // on every frame of their animations. All of them sit in the tile layer, without clipping,
        // so tiles drawn off-screen show up when the camera or the player zooms back out.
        val tileW = bakedTransform.tileWidth
        val tileH = bakedTransform.tileHeight
        val sortedTiles = remember(gameState.tiles) {
            gameState.tiles.filter { !it.isRemoved }.sortedWith(TileDrawOrder)
        }
        // The selected tile is picked up off the board, so it is drawn on top of everything
        val selectedTile = sortedTiles.firstOrNull { it.id == gameState.selectedTileId }
        val hinted = gameState.hintPair
        val isHinted = { tile: BoardTile ->
            (hinted != null) && ((tile.id == hinted.first) || (tile.id == hinted.second))
        }
        // Hints pulse in their own canvas; only a blocked flash outranks them
        val hasHintGlow = { tile: BoardTile ->
            isHinted(tile) && (tile.id != blockedFlashId) && (tile !== selectedTile)
        }

        // A resting tile with its steady highlight, drawn right after it so tiles in front still
        // cover the highlight like the tile itself
        val drawBoardTile: DrawScope.(BoardTile, Boolean) -> Unit = { tile, shadows ->
            val x = bakedTransform.tilePixelX(tile.x, tile.z)
            val y = bakedTransform.tilePixelY(tile.y, tile.z)
            TileRenderer.drawTile(
                scope = this,
                boardTile = tile,
                x = x,
                y = y,
                width = tileW,
                height = tileH,
                showCornerIndex = settings.showCornerIndex,
                look = tileLook,
                layerShading = lighting,
                dimmed = settings.highlightFreeTiles && !tile.isFree,
                lamp = tileLamp,
                shadows = shadows
            )
            val highlight = when {
                tile.id == blockedFlashId -> TileRenderer.Highlight.BLOCKED
                isHinted(tile) -> null
                tile.id in highlightedTileIds -> TileRenderer.Highlight.TUTORIAL
                tile.id in deadEndTileIds -> TileRenderer.Highlight.DEAD_END
                else -> null
            }
            if (highlight != null) {
                TileRenderer.drawHighlight(
                    scope = this,
                    x = x,
                    y = y,
                    width = tileW,
                    height = tileH,
                    highlight = highlight
                )
            }
        }

        // 1. The resting tiles
        val boardDescription = stringResource(R.string.board_description)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(tileLayer)
                .semantics { contentDescription = boardDescription }
        ) {
            for (tile in sortedTiles) {
                if (tile !== selectedTile && tile.id !in returningTileIds) drawBoardTile(tile, true)
            }
        }

        // 2. The hint's pulsing glow. On the board, tiles drawn after a hinted tile cover part of
        // its glow, so those are drawn again here on top of it: a few tiles per frame instead of
        // the whole board. Their shadows are already on the board below, so they are left out.
        if (hinted != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(tileLayer)
            ) {
                val pulse = 0.55f + (0.45f * hintPulse())
                val glows = ArrayList<Rect>(2)
                for (tile in sortedTiles) {
                    if (tile === selectedTile || tile.id in returningTileIds) continue
                    val x = bakedTransform.tilePixelX(tile.x, tile.z)
                    val y = bakedTransform.tilePixelY(tile.y, tile.z)
                    val body = Rect(x, y, x + tileW + bakedTransform.depthX, y + tileH + bakedTransform.depthY)
                    if (glows.any { it.overlaps(body) }) drawBoardTile(tile, false)
                    if (hasHintGlow(tile)) {
                        TileRenderer.drawHighlight(
                            scope = this,
                            x = x,
                            y = y,
                            width = tileW,
                            height = tileH,
                            highlight = TileRenderer.Highlight.HINT,
                            intensity = pulse
                        )
                        glows += body.inflate(tileW * HINT_GLOW_REACH)
                    }
                }
            }
        }

        // 3. The selected tile and matched pairs being raised, smashed into each other and
        // disappearing, on top of everything
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(tileLayer)
        ) {
            if (selectedTile != null) {
                val lift = TileRenderer.selectionLift(tileW)
                val x = bakedTransform.tilePixelX(selectedTile.x, selectedTile.z)
                val y = bakedTransform.tilePixelY(selectedTile.y, selectedTile.z)
                TileRenderer.drawTile(
                    scope = this,
                    boardTile = selectedTile,
                    x = x,
                    y = y,
                    width = tileW,
                    height = tileH,
                    showCornerIndex = settings.showCornerIndex,
                    look = tileLook,
                    layerShading = lighting,
                    lift = lift,
                    lamp = tileLamp
                )
                TileRenderer.drawHighlight(
                    scope = this,
                    x = x,
                    y = y,
                    width = tileW,
                    height = tileH,
                    highlight = TileRenderer.Highlight.SELECTED,
                    lift = lift
                )
            }

            for (smash in activeSmashes) {
                drawSmashAnimation(
                    smash = smash,
                    transform = bakedTransform,
                    density = density,
                    showCornerIndex = settings.showCornerIndex,
                    look = tileLook,
                    layerShading = lighting,
                    lamp = tileLamp
                )
            }
        }

        // The lamp's light has to cover the whole screen at any zoom, so instead of being scaled
        // with the tile layer it is drawn again wherever the board is: a single rectangle, cheap
        // to redraw on every frame of a pinch or camera animation
        if (lighting) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                boardLighting.drawFalloff(
                    scope = this,
                    lamp = lampOver(screenLamp, base = baseTransform, board = liveTransform()),
                )
            }
        }

        // In the same layer as the tiles, so their bounds follow a pinch without recomposing
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(tileLayer)
        ) {
            TileAccessibilityNodes(
                gameState = gameState,
                deadEndTileIds = deadEndTileIds,
                transform = bakedTransform,
                density = density,
                onTileClick = onTileClick
            )
        }
    }
}

/**
 * Invisible nodes on top of the canvas so screen readers can find, read and activate the tiles
 * that are not covered by other tiles. They have no pointer input, so normal taps still go to the
 * board's gesture detector.
 */
@Composable
private fun TileAccessibilityNodes(
    gameState: GameState,
    deadEndTileIds: Set<Int>,
    transform: BoardTransform,
    density: Density,
    onTileClick: (Int) -> Unit,
) {
    val uncoveredTiles = remember(gameState.tiles) {
        val activeTiles = gameState.tiles.filter { !it.isRemoved }
        val positions = activeTiles.map { it.position }
        activeTiles
            .filter { !BoardSolvabilityGenerator.isCovered(it.position, positions) }
            .sortedWith(compareBy<BoardTile> { it.y }.thenBy { it.x })
    }
    val nodeWidth = with(density) { (transform.tileWidth + transform.depthX).toDp() }
    val nodeHeight = with(density) { (transform.tileHeight + transform.depthY).toDp() }

    for (tile in uncoveredTiles) {
        key(tile.id) {
            val label = tileLabel(tile.tile)
            val state = stringResource(if (tile.isFree) R.string.tile_free else R.string.tile_blocked, label)
            val isHinted = gameState.hintPair?.let { it.first == tile.id || it.second == tile.id } == true
            val description = when {
                isHinted -> stringResource(R.string.tile_hinted, state)
                tile.id in deadEndTileIds -> stringResource(R.string.tile_dead_end, state)
                else -> state
            }
            val isSelected = tile.id == gameState.selectedTileId
            val px = transform.tilePixelX(tile.x, tile.z)
            val py = transform.tilePixelY(tile.y, tile.z)

            Box(
                modifier = Modifier
                    .offset { IntOffset(px.roundToInt(), py.roundToInt()) }
                    .size(nodeWidth, nodeHeight)
                    .semantics {
                        contentDescription = description
                        role = Role.Button
                        selected = isSelected
                        onClick {
                            onTileClick(tile.id)
                            true
                        }
                    }
            )
        }
    }
}

@Composable
private fun tileLabel(tile: Tile): String = when (tile.suit) {
    TileSuit.CHARACTER -> stringResource(R.string.tile_characters, tile.value)
    TileSuit.BAMBOO -> stringResource(R.string.tile_bamboo, tile.value)
    TileSuit.CIRCLE -> stringResource(R.string.tile_circles, tile.value)
    TileSuit.WIND -> stringResource(
        when (tile.value) {
            Tile.WIND_EAST -> R.string.tile_wind_east
            Tile.WIND_SOUTH -> R.string.tile_wind_south
            Tile.WIND_WEST -> R.string.tile_wind_west
            else -> R.string.tile_wind_north
        }
    )
    TileSuit.DRAGON -> stringResource(
        when (tile.value) {
            Tile.DRAGON_RED -> R.string.tile_dragon_red
            Tile.DRAGON_GREEN -> R.string.tile_dragon_green
            else -> R.string.tile_dragon_white
        }
    )
    TileSuit.SEASON -> stringResource(
        when (tile.value) {
            Tile.SEASON_SPRING -> R.string.tile_season_spring
            Tile.SEASON_SUMMER -> R.string.tile_season_summer
            Tile.SEASON_AUTUMN -> R.string.tile_season_autumn
            else -> R.string.tile_season_winter
        }
    )
    TileSuit.FLOWER -> stringResource(
        when (tile.value) {
            Tile.FLOWER_PLUM -> R.string.tile_flower_plum
            Tile.FLOWER_ORCHID -> R.string.tile_flower_orchid
            Tile.FLOWER_CHRYSANTHEMUM -> R.string.tile_flower_chrysanthemum
            else -> R.string.tile_flower_bamboo
        }
    )
}

private fun DrawScope.drawSmashAnimation(
    smash: SmashAnimationItem,
    transform: BoardTransform,
    density: Density,
    showCornerIndex: Boolean,
    look: TileLook,
    layerShading: Boolean,
    lamp: LampSpot
) {
    val p = smash.animatable.value
    val t1 = smash.tile1
    val t2 = smash.tile2

    val start1X = transform.tilePixelX(t1.x, t1.z)
    val start1Y = transform.tilePixelY(t1.y, t1.z)
    val start2X = transform.tilePixelX(t2.x, t2.z)
    val start2Y = transform.tilePixelY(t2.y, t2.z)

    val midX = (start1X + start2X) / 2f
    val midY = (start1Y + start2Y) / 2f

    val maxLift = with(density) { 16.dp.toPx() }

    // Phases:
    // Phase 1 (0..MATCH_LIFT_END): Raise off board
    // Phase 2 (MATCH_LIFT_END..MATCH_IMPACT): Smash into midpoint
    // Phase 3 (MATCH_IMPACT..1): Impact & Disappear
    val liftFraction = (p / MATCH_LIFT_END).coerceIn(0f, 1f)
    val liftY = -maxLift * liftFraction

    val frame = when {
        p < MATCH_LIFT_END -> {
            val s = 1f + 0.18f * liftFraction
            SmashFrame(
                x1 = start1X,
                y1 = start1Y + liftY,
                x2 = start2X,
                y2 = start2Y + liftY,
                scale = s,
                alpha = 1f,
                impactFraction = 0f
            )
        }
        p < MATCH_IMPACT -> {
            val rushRaw = (p - MATCH_LIFT_END) / (MATCH_IMPACT - MATCH_LIFT_END)
            val rushEased = rushRaw * rushRaw
            val s = 1.18f
            SmashFrame(
                x1 = start1X + (midX - start1X) * rushEased,
                y1 = start1Y + (midY - start1Y) * rushEased + liftY,
                x2 = start2X + (midX - start2X) * rushEased,
                y2 = start2Y + (midY - start2Y) * rushEased + liftY,
                scale = s,
                alpha = 1f,
                impactFraction = 0f
            )
        }
        else -> {
            val impact = (p - MATCH_IMPACT) / (1f - MATCH_IMPACT)
            val s = 1.18f * (1f - impact * 0.7f)
            val a = (1f - impact).coerceIn(0f, 1f)
            SmashFrame(
                x1 = midX,
                y1 = midY + liftY,
                x2 = midX,
                y2 = midY + liftY,
                scale = s,
                alpha = a,
                impactFraction = impact
            )
        }
    }

    // 1. Raised shadow cast on table plane during lift and rush
    if (frame.alpha > 0.05f && p < MATCH_IMPACT) {
        val shadowAlpha = 0.35f * liftFraction
        val shadowCorner = CornerRadius(transform.tileWidth * 0.085f)
        val shadowW = transform.tileWidth * frame.scale
        val shadowH = transform.tileHeight * frame.scale
        val shadowOffset = with(density) { (6.dp + 10.dp * liftFraction).toPx() }

        drawRoundRect(
            color = Color.Black.copy(alpha = shadowAlpha),
            topLeft = Offset(frame.x1 + shadowOffset, frame.y1 - liftY + shadowOffset * 0.7f),
            size = Size(shadowW, shadowH),
            cornerRadius = shadowCorner
        )
        drawRoundRect(
            color = Color.Black.copy(alpha = shadowAlpha),
            topLeft = Offset(frame.x2 + shadowOffset, frame.y2 - liftY + shadowOffset * 0.7f),
            size = Size(shadowW, shadowH),
            cornerRadius = shadowCorner
        )
    }

    // 2. Impact shockwave ring at collision midpoint; an undone pair just pops back out
    if (frame.impactFraction > 0f && !smash.reverse) {
        val shockRadius = frame.impactFraction * transform.tileWidth * 1.3f
        val shockAlpha = (1f - frame.impactFraction).coerceIn(0f, 1f)
        val center = Offset(
            midX + transform.tileWidth / 2f,
            midY + liftY + transform.tileHeight / 2f
        )
        drawCircle(
            color = GoldHighlight.copy(alpha = shockAlpha * 0.85f),
            radius = shockRadius,
            center = center,
            style = Stroke(width = with(density) { 3.5.dp.toPx() } * shockAlpha)
        )
        drawCircle(
            color = Color.White.copy(alpha = shockAlpha * 0.7f),
            radius = shockRadius * 0.65f,
            center = center,
            style = Stroke(width = with(density) { 2.dp.toPx() } * shockAlpha)
        )
    }

    // 3. Draw colliding raised tiles
    if (frame.alpha > 0.01f) {
        val sorted = listOf(t1 to (frame.x1 to frame.y1), t2 to (frame.x2 to frame.y2))
            .sortedWith(
                compareBy<Pair<BoardTile, Pair<Float, Float>>> { it.first.z }
                    .thenBy { it.second.first }  // X
                    .thenBy { it.second.second } // Y
            )

        for ((tile, pos) in sorted) {
            drawSingleAnimatingTile(
                tile = tile,
                posX = pos.first,
                posY = pos.second,
                scale = frame.scale,
                alpha = frame.alpha,
                transform = transform,
                showCornerIndex = showCornerIndex,
                look = look,
                layerShading = layerShading,
                lamp = lamp,
                // Matched tiles keep the selection ring while they fly together; undone ones
                // were never selected
                ring = !smash.reverse
            )
        }
    }
}

private fun DrawScope.drawSingleAnimatingTile(
    tile: BoardTile,
    posX: Float,
    posY: Float,
    scale: Float,
    alpha: Float,
    transform: BoardTransform,
    showCornerIndex: Boolean,
    look: TileLook,
    layerShading: Boolean,
    lamp: LampSpot,
    ring: Boolean
) {
    val pivot = Offset(posX + transform.tileWidth / 2f, posY + transform.tileHeight / 2f)
    val drawTileAndRing: DrawScope.() -> Unit = {
        TileRenderer.drawTile(
            scope = this,
            boardTile = tile.copy(isRemoved = false, isFree = true),
            x = posX,
            y = posY,
            width = transform.tileWidth,
            height = transform.tileHeight,
            showCornerIndex = showCornerIndex,
            look = look,
            layerShading = layerShading,
            lamp = lamp
        )
        if (ring) {
            TileRenderer.drawHighlight(
                scope = this,
                x = posX,
                y = posY,
                width = transform.tileWidth,
                height = transform.tileHeight,
                highlight = TileRenderer.Highlight.SELECTED
            )
        }
    }
    if (alpha < 0.99f) {
        // Bound the offscreen layer tightly around the scaled tile (with room for depth, shadow
        // and highlight glow) rather than 0..size, so zoomed/panned tiles aren't clipped
        val halfW = ((transform.tileWidth * 0.5f) + transform.depthX + (transform.tileWidth * 0.45f)) * scale
        val halfH = ((transform.tileHeight * 0.5f) + transform.depthY + (transform.tileHeight * 0.45f)) * scale
        if (!halfW.isFinite() || !halfH.isFinite() || halfW <= 0f || halfH <= 0f ||
            !pivot.x.isFinite() || !pivot.y.isFinite()
        ) return
        val bounds = Rect(
            left = pivot.x - halfW,
            top = pivot.y - halfH,
            right = pivot.x + halfW,
            bottom = pivot.y + halfH,
        )
        animAlphaPaint.alpha = alpha.coerceIn(0f, 1f)
        drawContext.canvas.saveLayer(bounds, animAlphaPaint)
        try {
            withTransform({ scale(scale, scale, pivot = pivot) }, drawTileAndRing)
        } finally {
            drawContext.canvas.restore()
        }
    } else {
        withTransform({ scale(scale, scale, pivot = pivot) }, drawTileAndRing)
    }
}

private val animAlphaPaint = Paint()

/**
 * Geometric transformation calculating exact tile positions and sizes
 * to guarantee that the constellation fits in the viewport.
 */
data class BoardTransform(
    val unitX: Float,
    val tileWidth: Float,
    val tileHeight: Float,
    val startX: Float,
    val startY: Float,
    val layerShiftX: Float,
    val layerShiftY: Float,
    val depthX: Float,
    val depthY: Float
) {
    fun tilePixelX(gridX: Float, layerZ: Int): Float {
        return startX + gridX * unitX - layerZ * layerShiftX
    }

    fun tilePixelY(gridY: Float, layerZ: Int): Float {
        return startY + gridY * (unitX * ASPECT_RATIO) - layerZ * layerShiftY
    }

    /**
     * This transform scaled by [scale] around [pivot] and then moved by [offset].
     */
    fun zoomed(scale: Float, offset: Offset, pivot: Offset): BoardTransform {
        if (scale == 1f && offset == Offset.Zero) return this
        return copy(
            unitX = unitX * scale,
            tileWidth = tileWidth * scale,
            tileHeight = tileHeight * scale,
            startX = (startX - pivot.x) * scale + pivot.x + offset.x,
            startY = (startY - pivot.y) * scale + pivot.y + offset.y,
            layerShiftX = layerShiftX * scale,
            layerShiftY = layerShiftY * scale,
            depthX = depthX * scale,
            depthY = depthY * scale,
        )
    }

    /**
     * How much bigger everything is here than in [from]: tile sizes, positions and the distances
     * between them all scale by this one factor.
     */
    fun scaleFrom(from: BoardTransform): Float {
        if (from.unitX <= 0f || !from.unitX.isFinite() || !unitX.isFinite()) return 1f
        return unitX / from.unitX
    }

    /** Where a point at [point] on a board laid out by [from] ends up on this one. */
    fun map(point: Offset, from: BoardTransform): Offset {
        val k = scaleFrom(from)
        return Offset(startX + ((point.x - from.startX) * k), startY + ((point.y - from.startY) * k))
    }

    companion object {
        const val ASPECT_RATIO = 1.333f // Mahjong tile ratio (width : height = 3 : 4)

        /** The transform for tiles [unitX] wide per grid unit, laid out from [startX], [startY]. */
        fun of(unitX: Float, startX: Float, startY: Float): BoardTransform {
            val tileW = unitX * 2f
            val tileH = tileW * ASPECT_RATIO
            val shiftX = tileW * LAYER_SHIFT_FACTOR_X
            val shiftY = tileH * LAYER_SHIFT_FACTOR_Y
            return BoardTransform(
                unitX = unitX,
                tileWidth = tileW,
                tileHeight = tileH,
                startX = startX,
                startY = startY,
                layerShiftX = shiftX,
                layerShiftY = shiftY,
                depthX = shiftX,
                depthY = shiftY
            )
        }
        const val LAYER_SHIFT_FACTOR_X = 0.08f
        const val LAYER_SHIFT_FACTOR_Y = 0.08f
    }
}

/**
 * The lamp, which hangs at [screenLamp] above the full board laid out by [base], as seen on a
 * board laid out by [board]: moved and scaled along with the board.
 */
private fun lampOver(screenLamp: LampSpot, base: BoardTransform, board: BoardTransform) = LampSpot(
    center = board.map(screenLamp.center, from = base),
    reach = screenLamp.reach * board.scaleFrom(base),
)

/**
 * Combines the caller's [contentPadding] (system bars, gesture zones, floating controls) with
 * the clearance needed to keep tiles inside [surface]'s stitched or framed border.
 */
internal fun effectiveBoardPadding(
    contentPadding: BoardPadding,
    surface: TableSurface,
    canvasWidth: Float,
    canvasHeight: Float,
): BoardPadding {
    val surfaceInset = TableSurfaceRenderer.playableInset(surface, canvasWidth, canvasHeight)
    return BoardPadding(
        left = max(contentPadding.left, surfaceInset),
        top = max(contentPadding.top, surfaceInset),
        right = max(contentPadding.right, surfaceInset),
        bottom = max(contentPadding.bottom, surfaceInset),
    )
}

internal fun computeBoardTransform(
    tiles: List<BoardTile>,
    availableWidth: Float,
    availableHeight: Float,
    paddingPx: BoardPadding,
    maxZoomFactor: Float = 1f,
    baseUnitX: Float = 0f,
    maxUnitX: Float = Float.MAX_VALUE
): BoardTransform {
    val aspectRatio = BoardTransform.ASPECT_RATIO

    // Calculate normalized bounds of the given tiles
    var minNormX = Float.MAX_VALUE
    var maxNormX = -Float.MAX_VALUE
    var minNormY = Float.MAX_VALUE
    var maxNormY = -Float.MAX_VALUE

    for (t in tiles) {
        val normLeft = t.x - t.z * (2f * BoardTransform.LAYER_SHIFT_FACTOR_X)
        val normRight = t.x + 2f - t.z * (2f * BoardTransform.LAYER_SHIFT_FACTOR_X) + (2f * BoardTransform.LAYER_SHIFT_FACTOR_X)
        val normTop = (t.y * aspectRatio) - t.z * (2f * aspectRatio * BoardTransform.LAYER_SHIFT_FACTOR_Y)
        val normBottom = ((t.y + 2f) * aspectRatio) - t.z * (2f * aspectRatio * BoardTransform.LAYER_SHIFT_FACTOR_Y) + (2f * aspectRatio * BoardTransform.LAYER_SHIFT_FACTOR_Y)

        if (normLeft < minNormX) minNormX = normLeft
        if (normRight > maxNormX) maxNormX = normRight
        if (normTop < minNormY) minNormY = normTop
        if (normBottom > maxNormY) maxNormY = normBottom
    }

    if (minNormX == Float.MAX_VALUE) {
        minNormX = 0f
        maxNormX = 10f
        minNormY = 0f
        maxNormY = 10f
    }

    val totalNormW = max(1f, maxNormX - minNormX)
    val totalNormH = max(1f, maxNormY - minNormY)

    val contentW = max(10f, availableWidth - paddingPx.left - paddingPx.right)
    val contentH = max(10f, availableHeight - paddingPx.top - paddingPx.bottom)

    var unitX = min(contentW / totalNormW, contentH / totalNormH)
    if (baseUnitX > 0f && maxZoomFactor > 1f) {
        unitX = min(unitX, baseUnitX * maxZoomFactor)
    }
    unitX = min(unitX, maxUnitX)

    val tileW = unitX * 2f
    val tileH = tileW * aspectRatio

    val layerShiftX = tileW * BoardTransform.LAYER_SHIFT_FACTOR_X
    val layerShiftY = tileH * BoardTransform.LAYER_SHIFT_FACTOR_Y

    val boardPixelW = totalNormW * unitX
    val boardPixelH = totalNormH * unitX

    val startX = paddingPx.left + (contentW - boardPixelW) * 0.5f - minNormX * unitX
    val startY = paddingPx.top + (contentH - boardPixelH) * 0.5f - minNormY * unitX

    return BoardTransform(
        unitX = unitX,
        tileWidth = tileW,
        tileHeight = tileH,
        startX = startX,
        startY = startY,
        layerShiftX = layerShiftX,
        layerShiftY = layerShiftY,
        depthX = layerShiftX,
        depthY = layerShiftY
    )
}

/**
 * Maps screen touch coordinate to top-most active tile.
 */
private fun findTappedTileId(
    touchX: Float,
    touchY: Float,
    tiles: List<BoardTile>,
    transform: BoardTransform
): Int? {
    // Test in reverse draw order (top-most visible tile first)
    val sorted = tiles
        .filter { !it.isRemoved }
        .sortedWith(TileDrawOrder.reversed())

    for (tile in sorted) {
        val px = transform.tilePixelX(tile.x, tile.z)
        val py = transform.tilePixelY(tile.y, tile.z)
        val right = px + transform.tileWidth + transform.depthX
        val bottom = py + transform.tileHeight + transform.depthY

        if (touchX in px..right && touchY in py..bottom) {
            return tile.id
        }
    }
    return null
}

/**
 * Pinch-to-zoom and pan detector for the board. Unlike `detectTransformGestures`, single-finger
 * drags are ignored (not consumed) when [canSingleFingerPan] is false, so slightly rolling taps
 * at 1x zoom are not silently cancelled.
 */
private suspend fun PointerInputScope.detectBoardTransformGestures(
    canSingleFingerPan: () -> Boolean,
    onGesture: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
) {
    awaitEachGesture {
        var zoom = 1f
        var pan = Offset.Zero
        var pastTouchSlop = false
        val touchSlop = viewConfiguration.touchSlop

        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val canceled = event.changes.any { it.isConsumed }
            if (!canceled) {
                val pressedCount = event.changes.count { it.pressed }
                val canTransform = (pressedCount >= 2) || canSingleFingerPan()
                if (!pastTouchSlop && !canTransform) {
                    zoom = 1f
                    pan = Offset.Zero
                } else {
                    val zoomChange = event.calculateZoom()
                    val panChange = event.calculatePan()

                    if (!pastTouchSlop) {
                        zoom *= zoomChange
                        pan += panChange

                        val centroidSize = event.calculateCentroidSize(useCurrent = false)
                        val zoomMotion = abs(1f - zoom) * centroidSize
                        val panMotion = pan.getDistance()

                        if ((zoomMotion > touchSlop) || (panMotion > touchSlop)) {
                            pastTouchSlop = true
                        }
                    }

                    if (pastTouchSlop) {
                        val centroid = event.calculateCentroid(useCurrent = false)
                        if ((zoomChange != 1f) || (panChange != Offset.Zero)) {
                            onGesture(centroid, panChange, zoomChange)
                        }
                        event.changes.forEach { change ->
                            if (change.positionChanged()) {
                                change.consume()
                            }
                        }
                    }
                }
            }
        } while (!canceled && event.changes.any { it.pressed })
    }
}
