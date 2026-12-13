package io.github.tutushubham.phoneoptimizer.feature.cachehelper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.access.usageAccess
import io.github.tutushubham.model.AccessState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ICON_PIXELS = 96

/** The apps and the access state are read again on every resume; only the user's choices are saved. */
@Composable
internal fun CacheHelperRoute(
    access: AccessProvider = LocalContext.current.let { context -> remember(context) { usageAccess(context) } },
    load: (Context, Boolean) -> List<AppRow> = { context, sizes ->
        launchableApps(context, if (sizes) reportedCacheBytes(context) else { _ -> null })
    },
    open: (Context, String) -> Boolean = ::openAppInfo,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    var state by rememberSaveable(stateSaver = CacheHelperStateSaver) { mutableStateOf(CacheHelperState()) }
    var apps by remember { mutableStateOf<List<AppRow>?>(null) }
    var granted by remember { mutableStateOf(false) }
    var accessFailed by remember { mutableStateOf(false) }
    var openFailed by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(access, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            access.refresh()
            val allowed = access.state.value == AccessState.Granted
            val read = withContext(Dispatchers.Default) { load(context, allowed) }
            apps = read
            granted = allowed
            // An empty answer is a failed read, not a phone without apps: keep the choices.
            if (read.isNotEmpty()) state = state.reconcile(read.map { it.packageName }.toSet())
        }
    }

    fun openCurrent(queue: GuidedQueue) {
        val packageName = queue.current ?: return
        val opened = open(context, packageName)
        openFailed = packageName.takeUnless { opened }
        state = state.copy(queue = if (opened) queue.markOpened(packageName) else queue)
    }

    fun show(queue: GuidedQueue) {
        openFailed = null
        state = state.copy(queue = queue)
        if (queue.done) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    CacheHelperScreen(
        apps = apps,
        state = state,
        sizes =
            when {
                granted -> Sizes.Granted
                accessFailed -> Sizes.Unavailable
                else -> Sizes.Needed
            },
        openFailed = openFailed,
        actions =
            CacheHelperActions(
                onState = { state = it },
                onAllow = { accessFailed = !access.request() },
                onStart = {
                    val before =
                        apps
                            .orEmpty()
                            .filter { it.packageName in state.selected }
                            .mapNotNull { app -> app.cacheBytes?.let { app.packageName to it } }
                            .toMap()
                    openCurrent(GuidedQueue(apps = state.selected, before = before))
                },
                onOpen = { state.queue?.let(::openCurrent) },
                onNext = {
                    state.queue?.forward()?.let {
                        show(it)
                        openCurrent(it)
                    }
                },
                onSkip = { state.queue?.let { show(it.forward()) } },
                onPrevious = { state.queue?.let { show(it.back()) } },
                onStop = {
                    openFailed = null
                    state = state.copy(queue = null)
                },
            ),
        icon = { AppIcon(it) },
    )
}

@Composable
private fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, packageName) {
        value =
            withContext(Dispatchers.Default) {
                runCatching {
                    val icon = context.packageManager.getApplicationIcon(packageName)
                    Bitmap.createBitmap(ICON_PIXELS, ICON_PIXELS, Bitmap.Config.ARGB_8888).also {
                        icon.setBounds(0, 0, ICON_PIXELS, ICON_PIXELS)
                        icon.draw(Canvas(it))
                    }
                }.getOrNull()
            }
    }
    Box(Modifier.size(40.dp)) {
        bitmap?.let { Image(it.asImageBitmap(), contentDescription = null, modifier = Modifier.size(40.dp)) }
    }
}
