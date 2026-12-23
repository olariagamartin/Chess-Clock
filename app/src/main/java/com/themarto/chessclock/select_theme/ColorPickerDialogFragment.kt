package com.themarto.chessclock.select_theme

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import kotlin.math.roundToInt
import android.widget.SeekBar
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.themarto.chessclock.R
import com.themarto.chessclock.databinding.DialogThemeColorBinding

class ColorPickerDialogFragment : DialogFragment() {
    companion object {
        const val RESULT = "themeColor"
        const val TOP = "top"
        const val COLOR = "color"

        fun newInstance(top: Boolean, color: Int) = ColorPickerDialogFragment().apply {
            arguments = bundleOf(TOP to top, COLOR to color)
        }
    }

    private var hsv = FloatArray(3)
    private var input = ""

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogThemeColorBinding.inflate(layoutInflater)
        val top = requireArguments().getBoolean(TOP)
        val initial = requireArguments().getInt(COLOR)
        hsv = savedInstanceState?.getFloatArray("hsv") ?: FloatArray(3).also {
            Color.colorToHSV(initial, it)
        }
        input = savedInstanceState?.getString("input") ?: ThemeUtils.hex(initial)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (top) R.string.theme_top else R.string.theme_bottom)
            .setView(binding.root)
            .setNegativeButton(R.string.cancel_button, null)
            .setPositiveButton(R.string.theme_apply) { _, _ ->
                ThemeUtils.parseHex(input)?.let {
                    parentFragmentManager.setFragmentResult(RESULT, bundleOf(TOP to top, COLOR to it))
                }
            }.create()

        val density = resources.displayMetrics.density
        val track = GradientDrawable().apply {
            orientation = GradientDrawable.Orientation.LEFT_RIGHT
            cornerRadius = 6 * density
            setSize(0, (12 * density).roundToInt())
        }
        binding.brightness.progressDrawable = track
        val sample = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setStroke(1, 0x44000000)
        }
        binding.sample.background = sample

        fun updateTrack() {
            val bright = Color.HSVToColor(floatArrayOf(hsv[0], hsv[1], 1f))
            track.colors = intArrayOf(Color.BLACK, bright)
        }

        fun renderSelection() {
            binding.wheel.setSelection(hsv[0], hsv[1])
            binding.brightness.progress = (hsv[2] * 255).roundToInt()
            updateTrack()
            sample.setColor(Color.HSVToColor(hsv))
        }

        fun validate() {
            val valid = ThemeUtils.parseHex(input) != null
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = valid
            binding.hexField.error = if (valid) null else getString(R.string.theme_invalid)
        }

        // Keep the wheel's continuous HSV values when updating the 8-bit hex field.
        var updatingHex = false
        fun showColor() {
            val color = Color.HSVToColor(hsv)
            sample.setColor(color)
            input = ThemeUtils.hex(color)
            updatingHex = true
            binding.hexInput.setText(input)
            binding.hexInput.setSelection(input.length)
            updatingHex = false
            validate()
        }

        binding.wheel.onChange = { hue, saturation ->
            hsv[0] = hue
            hsv[1] = saturation
            updateTrack()
            showColor()
        }
        binding.brightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                hsv[2] = progress / 255f
                showColor()
            }
        })
        binding.hexInput.setText(input)
        binding.hexInput.doAfterTextChanged { text ->
            if (updatingHex) return@doAfterTextChanged
            input = text.toString()
            ThemeUtils.parseHex(input)?.let {
                Color.colorToHSV(it, hsv)
                renderSelection()
            }
            validate()
        }
        renderSelection()
        dialog.setOnShowListener { validate() }
        return dialog
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putFloatArray("hsv", hsv.copyOf())
        outState.putString("input", input)
    }
}
