package io.github.tutushubham.phoneoptimizer

import androidx.annotation.StringRes

/** The Permission manager's words for an access that only one flavor has; the strings live in its module. */
internal data class AccessCopy(
    @StringRes val name: Int,
    @StringRes val open: Int,
    val disclosure: DisclosureCopy,
)

internal data class DisclosureCopy(
    @StringRes val title: Int,
    @StringRes val body: Int,
    @StringRes val accept: Int,
    @StringRes val decline: Int,
    @StringRes val settingsNote: Int,
    @StringRes val settings: Int,
)
