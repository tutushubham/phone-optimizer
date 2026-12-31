package io.github.tutushubham.phoneoptimizer

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints

// Below this the words get too small to read; the content then keeps its size and scrolls.
private const val SMALLEST_SCALE = 0.6f

/**
 * Draws content that is a little taller than [height] pixels smaller, so it ends at [height]: a tabletop's top
 * half is often a few dp short of the hero. 0 or less leaves the content as it is.
 */
internal fun Modifier.fitHeight(height: () -> Int): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val limit = height()
        val wanted = if (limit > 0 && placeable.height > limit) limit.toFloat() / placeable.height else 1f
        val scale = if (wanted < SMALLEST_SCALE) 1f else wanted
        layout(placeable.width, (placeable.height * scale).toInt()) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
        }
    }
