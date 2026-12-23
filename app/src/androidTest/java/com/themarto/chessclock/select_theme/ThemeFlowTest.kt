package com.themarto.chessclock.select_theme

import android.view.View
import android.widget.TextView
import androidx.core.view.descendants
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.themarto.chessclock.MainActivity
import com.themarto.chessclock.R
import org.junit.Assert.*
import org.junit.Test

class ThemeFlowTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    // Wait for navigation, Room emissions and ListAdapter diffs, without injecting input.
    private fun ActivityScenario<MainActivity>.awaitView(
        id: Int, expected: String? = null, action: (View) -> Unit = {}
    ) {
        repeat(100) {
            var found = false
            onActivity { activity ->
                val root = activity.window.decorView as android.view.ViewGroup
                val target = root.descendants.firstOrNull {
                    it.id == id && it.isShown && it.isEnabled &&
                        (expected == null || (it as? TextView)?.text?.toString() == expected)
                }
                if (target != null) {
                    found = true
                    action(target)
                }
            }
            if (found) return
            Thread.sleep(50)
        }
        fail("Missing ${context.resources.getResourceName(id)} $expected")
    }

    private fun ActivityScenario<MainActivity>.tap(id: Int) = awaitView(id) { assertTrue(it.performClick()) }

    private fun ActivityScenario<MainActivity>.openThemes() {
        tap(R.id.actionGoToSettings)
        tap(R.id.select_theme)
    }

    @Test fun presetSelectionSurvivesBackAndRecreation() {
        val prefs = ThemeUtils.preferences(context)
        val previous = prefs.getInt(ThemeUtils.SELECTED_THEME_KEY, 0)
        try {
            prefs.edit().remove(ThemeUtils.CUSTOM_KEY).putInt(ThemeUtils.SELECTED_THEME_KEY, 4).commit()
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.openThemes()
                scenario.awaitView(R.id.activeName, context.getString(R.string.theme_lime))
                scenario.awaitView(R.id.name, context.getString(R.string.theme_classic)) {
                    assertTrue((it.parent.parent.parent as View).performClick())
                }
                scenario.awaitView(R.id.activeName, context.getString(R.string.theme_classic))
                scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
                scenario.awaitView(R.id.addClock)
                scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
                scenario.recreate()
                scenario.awaitView(R.id.actionGoToSettings)
                assertEquals(1, ThemeUtils.selectedPreset(context).id)
            }
        } finally {
            prefs.edit().putInt(ThemeUtils.SELECTED_THEME_KEY, previous).commit()
        }
    }

    @Test fun customContrast() {
        for (color in listOf(-1, android.graphics.Color.BLACK, 0xFF777777.toInt())) {
            val palette = ThemeUtils.customPalette(color, color)
            assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(palette.topText, color) >= 4.5)
            assertEquals(palette.topText, palette.bottomText)
        }
    }

    @Test fun createDoesNotSelect() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.openThemes()
            scenario.tap(R.id.create)
            scenario.awaitView(R.id.nameField) {
                it.findViewById<TextView>(R.id.name).text = "  Tournament Teal  "
            }
            fun choose(section: Int) = scenario.awaitView(section) {
                val choices = it.findViewById<android.view.ViewGroup>(R.id.choices)
                choices.getChildAt(1).performClick()
            }
            choose(R.id.upper)
            choose(R.id.lower)
            scenario.tap(R.id.swap)
            scenario.tap(R.id.swap)
            scenario.recreate()
            scenario.awaitView(R.id.name, "  Tournament Teal  ")
            scenario.tap(R.id.save)
            scenario.awaitView(R.id.activeName, context.getString(R.string.theme_classic))
            scenario.awaitView(R.id.name, "Tournament Teal") {
                assertTrue((it.parent.parent.parent as View).performClick())
            }
            scenario.awaitView(R.id.activeName, "Tournament Teal")
            val selectedId = ThemeUtils.preferences(context).getLong(ThemeUtils.CUSTOM_KEY, -1)
            assertTrue(selectedId > 0)
            scenario.tap(R.id.edit)
            scenario.awaitView(R.id.name, "Tournament Teal") { (it as TextView).text = "Updated" }
            scenario.tap(R.id.save)
            scenario.awaitView(R.id.activeName, "Updated")
            assertEquals(selectedId, ThemeUtils.preferences(context).getLong(ThemeUtils.CUSTOM_KEY, -1))
            scenario.tap(R.id.edit)
            scenario.awaitView(R.id.name, "Updated")
            scenario.onActivity {
                val host = it.supportFragmentManager.findFragmentById(R.id.navHostFragment)!!
                val fragment = host.childFragmentManager.primaryNavigationFragment!!
                androidx.lifecycle.ViewModelProvider(fragment)[EditThemeViewModel::class.java].delete()
            }
            scenario.awaitView(R.id.activeName, context.getString(R.string.theme_classic))
            assertFalse(ThemeUtils.preferences(context).contains(ThemeUtils.CUSTOM_KEY))
        }
    }

    @Test fun shippedColors() {
        val themes = ThemeUtils.catalog(InstrumentationRegistry.getInstrumentation().targetContext)
        val gold = themes[4].palette
        assertEquals(gold.bottom, gold.topText)
        assertEquals(gold.top, gold.bottomText)
        assertEquals(listOf("424242 F5F5F5", "E56997 66D2D6", "74BDCB FFA384",
            "5CD85A 08313A", "FAD02C 333652", "FC2E20 010100"), themes.map {
            with(it.palette) { "${ThemeUtils.hex(top)} ${ThemeUtils.hex(bottom)}".replace("#", "") }
        })
    }
}
