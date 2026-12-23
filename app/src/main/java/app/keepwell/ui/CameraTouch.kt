package app.keepwell.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import app.keepwell.stage.Feed
import kotlin.math.abs

/**
 * The fingers on a camera: one pans, two pinch, as Compose's detectTransformGestures has it, and
 * it also tells how fast the pan was as the last finger left. [onDown] runs as the first finger
 * lands and [onMove] for every move past the touch slop. [onUp] ends the gesture with the pan's
 * speed in pixels a second (zero when the fingers rested first, or another gesture took them) and
 * whether the camera was moved. While a finger is down Godot draws at its full rate ([Feed.touched]).
 */
internal suspend fun PointerInputScope.detectCamera(
    onDown: () -> Unit,
    onMove: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
    onUp: (speed: Offset, moved: Boolean) -> Unit,
) = awaitEachGesture {
    var zoomed = 1f
    var panned = Offset.Zero
    var moved = false
    var taken = false
    val tracker = VelocityTracker()
    // The pan summed up, so the speed does not jump when a second finger lands or leaves.
    var way = Offset.Zero
    var fingers = 0
    var lastMove = 0L
    var now = 0L
    awaitFirstDown(requireUnconsumed = false)
    Feed.touched = true
    try {
        onDown()
        do {
            val event = awaitPointerEvent()
            now = event.changes.maxOf { it.uptimeMillis }
            taken = event.changes.any { it.isConsumed }
            if (!taken) {
                val zoom = event.calculateZoom()
                val pan = event.calculatePan()
                if (!moved) {
                    zoomed *= zoom
                    panned += pan
                    val spread = abs(1 - zoomed) * event.calculateCentroidSize(useCurrent = false)
                    moved = spread > viewConfiguration.touchSlop || panned.getDistance() > viewConfiguration.touchSlop
                }
                if (moved) {
                    val down = event.changes.count { it.pressed }
                    // A pinch ends one finger at a time, so the speed starts again with each change.
                    if (down != fingers && down > 0) tracker.resetTracking()
                    if (down > 0) fingers = down
                    if (pan != Offset.Zero) {
                        way += pan
                        tracker.addPosition(now, way)
                        lastMove = now
                    }
                    if (zoom != 1f || pan != Offset.Zero) onMove(event.calculateCentroid(useCurrent = false), pan, zoom)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            }
        } while (!taken && event.changes.any { it.pressed })
    } finally {
        Feed.touched = false
        // A finger that rested before it left throws nothing.
        val thrown = moved && !taken && now - lastMove <= REST_MS
        onUp(if (thrown) tracker.calculateVelocity().let { Offset(it.x, it.y) } else Offset.Zero, moved)
    }
}

/** A finger that has not moved for this long has stopped, as Android's own velocity tracker has it. */
private const val REST_MS = 40L
