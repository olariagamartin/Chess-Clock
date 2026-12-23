package com.themarto.chessclock.select_theme

import android.view.MotionEvent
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

    @Test fun createPickSelectEditAndDelete() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.openThemes()
            scenario.tap(R.id.create)
            scenario.awaitView(R.id.nameField) {
                it.findViewById<TextView>(R.id.name).text = "  Tournament Teal  "
            }
            fun choose(section: Int) = scenario.awaitView(section) {
                val choices = it.findViewById<android.view.ViewGroup>(R.id.choices)
                choices.getChildAt(2).performClick()
            }
            choose(R.id.upper)
            choose(R.id.lower)
            fun picker(section: Int, hex: String, rotate: Boolean) {
                scenario.awaitView(section) { it.findViewById<View>(R.id.custom).performClick() }
                fun dialog(activity: MainActivity): androidx.appcompat.app.AlertDialog {
                    val host = activity.supportFragmentManager.findFragmentById(R.id.navHostFragment)!!
                    val fragment = host.childFragmentManager.primaryNavigationFragment!!
                    val manager = fragment.childFragmentManager
                    manager.executePendingTransactions()
                    return (manager.findFragmentByTag("picker") as ColorPickerDialogFragment)
                        .requireDialog() as androidx.appcompat.app.AlertDialog
                }
                scenario.onActivity {
                    val dialog = dialog(it)
                    val input = dialog.findViewById<TextView>(R.id.hexInput)!!
                    val wheel = dialog.findViewById<ColorWheelView>(R.id.wheel)!!
                    assertTrue(wheel.width > 0 && wheel.height > 0)
                    fun touch(x: Float) {
                        val now = android.os.SystemClock.uptimeMillis()
                        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                            val event = MotionEvent.obtain(now, now, action, x, wheel.height / 2f, 0)
                            try {
                                assertTrue(wheel.dispatchTouchEvent(event))
                            } finally {
                                event.recycle()
                            }
                        }
                    }
                    input.text = "#FFFFFF"
                    val center = wheel.width / 2f
                    val edge = minOf(wheel.width, wheel.height) / 2f - 1f
                    touch(center + edge)
                    assertEquals("#FF0000", input.text.toString())
                    touch(center - edge)
                    assertEquals("#00FFFF", input.text.toString())
                    touch(center)
                    assertEquals("#FFFFFF", input.text.toString())
                    input.text = "#808080"
                    touch(center + edge)
                    assertEquals("#800000", input.text.toString())
                    input.text = "#12345678"
                    assertFalse(dialog.getButton(-1).isEnabled)
                    input.text = hex
                    assertTrue(dialog.getButton(-1).isEnabled)
                }
                if (rotate) scenario.recreate()
                scenario.onActivity {
                    val dialog = dialog(it)
                    assertEquals(hex, dialog.findViewById<TextView>(R.id.hexInput)!!.text.toString())
                    dialog.getButton(-1).performClick()
                }
            }
            picker(R.id.upper, "0060a8", true)
            picker(R.id.lower, "#26C6DA", false)
            scenario.awaitView(R.id.hex, "#0060A8")
            scenario.awaitView(R.id.hex, "#26C6DA")
            scenario.tap(R.id.swap)
            scenario.awaitView(R.id.upper) {
                assertEquals("#26C6DA", it.findViewById<TextView>(R.id.hex).text.toString())
            }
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
            scenario.awaitView(R.id.upper) {
                assertEquals("#0060A8", it.findViewById<TextView>(R.id.hex).text.toString())
            }
            scenario.awaitView(R.id.lower) {
                assertEquals("#26C6DA", it.findViewById<TextView>(R.id.hex).text.toString())
            }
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

    @Test fun editThemeDonationButtonNavigatesToDonations() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.openThemes()
            scenario.tap(R.id.create)
            scenario.tap(R.id.donation_button)
            scenario.awaitView(R.id.toolbar, context.getString(R.string.donations_title))
        }
    }

    @Test fun missingCustomFallsBackAfterLoading() {
        val preferences = ThemeUtils.preferences(context)
        preferences.edit().putLong(ThemeUtils.CUSTOM_KEY, Long.MAX_VALUE)
            .putInt(ThemeUtils.SELECTED_THEME_KEY, 5).commit()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.openThemes()
            scenario.awaitView(R.id.activeName, context.getString(R.string.theme_classic))
            assertFalse(preferences.contains(ThemeUtils.CUSTOM_KEY))
            assertEquals(1, ThemeUtils.selectedPreset(context).id)
        }
    }

    @Test fun runtimeTracksEveryPreset() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.awaitView(R.id.actionGoToSettings)
            scenario.onActivity { activity ->
                val model = androidx.lifecycle.ViewModelProvider(activity)[ThemesViewModel::class.java]
                val clocks = com.themarto.chessclock.databinding.FragmentClocksBinding.bind(
                    activity.findViewById<View>(R.id.clock1_container).parent as View)
                for (theme in ThemeUtils.catalog(activity).reversed()) {
                    model.select(theme.key)
                    val palette = theme.palette
                    assertEquals(palette.top, (clocks.clock1Container.background as android.graphics.drawable.ColorDrawable).color)
                    assertEquals(palette.bottom, (clocks.clock2Container.background as android.graphics.drawable.ColorDrawable).color)
                    assertEquals(palette.topText, clocks.clock1.textViewClock.currentTextColor)
                    assertEquals(palette.bottomText, clocks.clock2.textViewHint.currentTextColor)
                    assertEquals(palette.topText, clocks.clock1.textMovementsCount.currentTextColor)
                    assertEquals(palette.bottomText, clocks.clock2.alertTimeIcon.imageTintList?.defaultColor)
                }
            }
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

    @Test fun runtimeTracksEveryPresetInClockList() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.tap(R.id.actionGoToSettings)
            scenario.awaitView(R.id.clock_list)
            scenario.onActivity { activity ->
                val model = androidx.lifecycle.ViewModelProvider(activity)[ThemesViewModel::class.java]
                val recyclerView = activity.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.clock_list)
                val cardView = recyclerView.getChildAt(0).findViewById<com.google.android.material.card.MaterialCardView>(R.id.card_view)
                val fab = activity.findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.addClock)
                for (theme in ThemeUtils.catalog(activity).reversed()) {
                    model.select(theme.key)
                    val palette = theme.palette
                    assertEquals(palette.top, cardView.cardBackgroundColor.defaultColor)
                    assertEquals(palette.top, fab.backgroundTintList?.defaultColor)
                }
            }
        }
    }
}
