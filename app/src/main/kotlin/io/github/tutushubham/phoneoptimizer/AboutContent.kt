package io.github.tutushubham.phoneoptimizer

import android.content.Context
import io.github.tutushubham.settings.AboutContact
import io.github.tutushubham.settings.AboutInfo
import io.github.tutushubham.settings.License

/** What About says that does not come from a string resource. Pure, so a test can build it for either flavor. */
data class AboutFacts(
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val maker: String,
    val privacy: String,
    val contactLabel: String,
    val contactValue: String,
    val flavorLine: String?,
    val licenses: List<License> = emptyList(),
)

internal fun AboutFacts.toInfo() =
    AboutInfo(
        appName = appName,
        versionName = versionName,
        versionCode = versionCode,
        maker = maker,
        privacy = privacy,
        contact = AboutContact(contactLabel, contactValue),
        flavorLine = flavorLine,
        licenses = licenses,
    )

/**
 * X5: the contact row must carry a real address before the first release. Until then it shows the marked
 * placeholder from `strings.xml`, and [ReleaseGate] reports it.
 */
internal object ReleaseGate {
    private const val MARK = "NOT SET"

    fun isPlaceholder(contact: String): Boolean = contact.isBlank() || contact.startsWith(MARK)

    /** What stops a release, or null. */
    fun problem(facts: AboutFacts): String? = if (isPlaceholder(facts.contactValue)) "About contact is still the placeholder (X5)" else null
}

/** The address behind a contact row, or null when the row is not an address. */
internal fun mailtoUri(contact: String): String? {
    val usable = "@" in contact && !ReleaseGate.isPlaceholder(contact) && ' ' !in contact
    return if (usable) "mailto:$contact" else null
}

/** The facts for this build. Both flavors are offline (X8), so one privacy text is true for both; only `full` names the advanced layer. */
internal fun aboutFacts(
    context: Context,
    flavor: String = BuildConfig.FLAVOR,
    versionName: String = BuildConfig.VERSION_NAME,
    versionCode: Long = BuildConfig.VERSION_CODE.toLong(),
): AboutFacts =
    AboutFacts(
        appName = context.getString(R.string.app_name),
        versionName = versionName,
        versionCode = versionCode,
        maker = context.getString(R.string.about_maker),
        privacy = context.getString(R.string.about_privacy),
        contactLabel = context.getString(R.string.about_contact_label),
        contactValue = context.getString(R.string.about_contact_placeholder),
        flavorLine = if (flavor == "full") context.getString(R.string.about_flavor_full) else null,
    )
