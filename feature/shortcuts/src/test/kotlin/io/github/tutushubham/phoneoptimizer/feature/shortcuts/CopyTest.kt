package io.github.tutushubham.phoneoptimizer.feature.shortcuts

import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** F2.4, F6.2, X9: the screen opens or explains; it never claims to kill, boost, clean or change settings itself. */
class CopyTest {
    @Test
    fun noKillBoostOrSelfChangeClaims() {
        val xml = File("src/main/res/values/strings.xml").readText()
        val strings = Regex("<string name=\"[^\"]+\">(.*?)</string>").findAll(xml).map { it.groupValues[1] }.toList()
        assertTrue("no strings read: the check would pass on nothing", strings.size >= 5)
        val banned = Regex("(?i)\\b(kill|boost|speed up|free up|clean|optimi[sz]e|turbo|close apps|enable|set|turn on|turn off)\\b")
        strings.forEach { assertNull("banned wording in: $it", banned.find(it)?.value) }
    }
}
