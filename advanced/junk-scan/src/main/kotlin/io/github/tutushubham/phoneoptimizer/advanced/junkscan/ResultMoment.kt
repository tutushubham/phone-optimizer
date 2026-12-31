package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import io.github.tutushubham.designsystem.ResultCard
import io.github.tutushubham.designsystem.ResultRow
import io.github.tutushubham.designsystem.dsEffectsSpec
import io.github.tutushubham.designsystem.dsSpatialSpec
import io.github.tutushubham.designsystem.systemReducedMotion
import io.github.tutushubham.model.Source
import io.github.tutushubham.scan.formatBytes

internal const val BLOCKS_TAG = "junk-result-blocks"
private const val MOST_BLOCKS = 7

// The value keeps its own direction, so "9.0 GB" is not turned round in a mirrored layout.
internal fun isolated(value: String) = "\u2068$value\u2069"

/** One block per deleted file, the largest first; past [MOST_BLOCKS] the rest are one block. */
internal fun blocks(sizes: List<Long>): List<Long> {
    val sorted = sizes.filter { it > 0 }.sortedDescending()
    val rest = sorted.drop(MOST_BLOCKS).sum()
    return sorted.take(MOST_BLOCKS) + listOfNotNull(rest.takeIf { it > 0 })
}

/**
 * docs/screens/junk-scan.md, "Result moment": the deleted files' blocks shrink once into the phone's free space
 * before and after. Nothing is shown for a run that removed nothing, broke off, or has no readings.
 */
@Composable
internal fun ResultMoment(
    deletion: Deletion,
    played: Boolean,
    onPlayed: () -> Unit,
) {
    val before = deletion.freeBefore
    val after = deletion.freeAfter
    if (deletion.broken || deletion.deleted == 0 || before == null || after == null) return

    val reduced = systemReducedMotion()
    val progress = remember { Animatable(if (played) 1f else 0f) }
    val spec = if (reduced) dsEffectsSpec<Float>() else dsSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        if (!played) {
            onPlayed()
            progress.animateTo(1f, spec)
        }
    }
    val rows =
        listOf(
            ResultRow(stringResource(R.string.junk_free_before), isolated(formatBytes(before)), Source.Reported),
            ResultRow(stringResource(R.string.junk_free_after), isolated(formatBytes(after)), Source.Reported),
        )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val done = progress.value.coerceIn(0f, 1f)
        val sizes = blocks(deletion.deletedSizes)
        if (!reduced && done < 1f && sizes.isNotEmpty()) Blocks(sizes, done)
        ResultCard(rows, Modifier.graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) })
        Text(stringResource(R.string.junk_free_note), style = MaterialTheme.typography.bodySmall)
    }
}

// Decoration: the card says everything, so screen readers skip this.
@Composable
private fun Blocks(
    sizes: List<Long>,
    done: Float,
) {
    val colors = MaterialTheme.colorScheme.let { listOf(it.primary, it.secondary, it.tertiary) }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 64.dp * done)
                .height(48.dp * (1f - done))
                .clearAndSetSemantics { testTag = BLOCKS_TAG },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        sizes.forEachIndexed { index, size ->
            Box(
                Modifier
                    .weight(size.toFloat())
                    .fillMaxHeight()
                    .background(colors[index % colors.size], MaterialTheme.shapes.extraSmall),
            )
        }
    }
}
