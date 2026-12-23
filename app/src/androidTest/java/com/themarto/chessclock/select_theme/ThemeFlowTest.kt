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
            prefs.edit().putInt(ThemeUtils.SELECTED_THEME_KEY, 4).commit()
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
