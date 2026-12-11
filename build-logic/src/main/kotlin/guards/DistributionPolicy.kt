package guards

import org.gradle.api.GradleException

/** The `distribution-policy` file: `key: value` lines, a key repeated for each value, `#` comments. */
class DistributionPolicy(private val values: Map<String, List<String>>) {
    /** The values of a required [key]; a missing key fails, so a guard can never pass on an empty list. */
    fun list(key: String): List<String> =
        values[key]?.takeIf { it.isNotEmpty() } ?: throw GradleException("distribution-policy: no values for '$key'")

    /** The values of an optional [key], possibly none. */
    fun optional(key: String): List<String> = values[key].orEmpty()

    companion object {
        fun parse(text: String): DistributionPolicy {
            val values = linkedMapOf<String, MutableList<String>>()
            text.lines().forEachIndexed { index, raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
                val key = line.substringBefore(":", "").trim()
                val value = line.substringAfter(":", "").trim()
                if (key.isEmpty() || value.isEmpty()) {
                    throw GradleException("distribution-policy line ${index + 1}: expected 'key: value', got '$line'")
                }
                values.getOrPut(key) { mutableListOf() } += value
            }
            return DistributionPolicy(values)
        }

        /** A pattern ending in `*` matches by prefix, any other exactly. */
        fun matches(pattern: String, name: String): Boolean =
            if (pattern.endsWith("*")) name.startsWith(pattern.dropLast(1)) else name == pattern
    }
}
