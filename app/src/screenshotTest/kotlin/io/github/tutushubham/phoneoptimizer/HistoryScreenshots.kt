package io.github.tutushubham.phoneoptimizer

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import io.github.tutushubham.designsystem.DsTheme
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.model.ActionResult
import io.github.tutushubham.model.ActionStatus
import io.github.tutushubham.model.FeatureId
import io.github.tutushubham.model.HistoryEntry
import java.time.Instant
import java.util.TimeZone

private val registry = FeatureRegistry(emptyList())

private fun entry(
    status: ActionStatus,
    count: Int,
    at: String,
) = HistoryEntry(FeatureId("x"), Instant.parse(at), ActionResult(status, count))

@Composable
private fun Shot(entries: List<HistoryEntry>) {
    // The references must not depend on where they are rendered.
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    DsTheme(lightColorScheme()) {
        Surface(color = MaterialTheme.colorScheme.background) { HistoryContent(entries, registry) }
    }
}

@PreviewTest
@Preview(widthDp = 360, heightDp = 400)
@Composable
fun HistoryEmpty() = Shot(emptyList())

// The retention header, an interrupted and an undone entry.
@PreviewTest
@Preview(widthDp = 360, heightDp = 640, locale = "en-rGB")
@Composable
fun HistoryEntries() =
    Shot(
        listOf(
            entry(ActionStatus.Interrupted, 3, "2026-12-12T12:00:00Z"),
            entry(ActionStatus.Undone, 2, "2026-12-10T12:00:00Z"),
        ),
    )
