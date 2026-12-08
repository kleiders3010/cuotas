package com.jurisgames.cuotas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every text the app shows has its Spanish (APP-RULES 180), and the app-wide rules that can be read from the source. */
class SpanishTest {
    private val dir = File("src/main/java/com/jurisgames/cuotas")

    @Test fun everyTextIsTranslated() {
        val keys = mutableSetOf<String>()
        for (f in dir.listFiles()!!.filter { it.name.endsWith(".kt") && it.name != "Strings.kt" }) {
            Regex("""(?<![A-Za-z])tr\("((?:[^"\\]|\\.)*)"""").findAll(f.readText()).forEach { keys += it.groupValues[1] }
        }
        keys += Feedback.kinds.map { it.second }
        assertTrue("found only ${keys.size} texts", keys.size > 50)
        val missing = keys.filter { !ES.containsKey(it.replace("\\\"", "\"")) }
        assertTrue("no Spanish for: $missing", missing.isEmpty())
    }

    /** APP-RULES 219: no translated text that no screen uses. */
    @Test fun everyTranslationIsUsed() {
        val code = dir.listFiles()!!.filter { it.name.endsWith(".kt") && it.name != "Strings.kt" }.joinToString("\n") { it.readText() }
        val unused = ES.keys.filter { !code.contains("\"" + it + "\"") }
        assertTrue("unused: $unused", unused.isEmpty())
    }

    /** APP-RULES Feedback: "Send feedback" is in the main menu itself and the app sends its own id. */
    @Test fun feedbackIsInTheMainMenu() {
        val app = File(dir, "CuotasApp.kt").readText()
        val menu = app.substringAfter("DropdownMenu(expanded = menu").substringBefore("\n                        }\n")
        assertTrue(menu.contains("testTag(\"feedbackMenu\")"))
        assertTrue(Feedback.json("idea", "hola", "", "1.0.0", null).contains("\"app\": \"cuotas\""))
        val readme = File("../../README.md").readText()
        assertTrue(readme.contains("## Problems or ideas") && readme.contains("/issues") && readme.contains("hello@jurisgames.com"))
    }

    /** APP-RULES 216: the activity keeps running through rotation, dark mode and the keyboard. */
    @Test fun manifestKeepsTheActivity() {
        val m = File("src/main/AndroidManifest.xml").readText()
        assertTrue(m.contains("android:configChanges=\"orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|keyboard|navigation|uiMode|density\""))
        assertEquals(1, Regex("uses-permission").findAll(m).count()) // internet, for feedback only
    }
}
