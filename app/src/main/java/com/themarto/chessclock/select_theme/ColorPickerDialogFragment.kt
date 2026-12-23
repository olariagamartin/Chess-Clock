package com.themarto.chessclock.select_theme

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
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

    private var sample = Color.BLACK
    private var input = ""

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogThemeColorBinding.inflate(layoutInflater)
        val top = requireArguments().getBoolean(TOP)
        sample = savedInstanceState?.getInt(COLOR) ?: requireArguments().getInt(COLOR)
        input = savedInstanceState?.getString("input") ?: ThemeUtils.hex(sample)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (top) R.string.theme_top else R.string.theme_bottom)
            .setView(binding.root)
            .setNegativeButton(R.string.cancel_button, null)
            .setPositiveButton(R.string.theme_apply) { _, _ ->
                ThemeUtils.parseHex(input)?.let {
                    parentFragmentManager.setFragmentResult(RESULT, bundleOf(TOP to top, COLOR to it))
                }
            }.create()

        fun render() {
            binding.sample.setBackgroundColor(sample)
            binding.red.progress = Color.red(sample)
            binding.green.progress = Color.green(sample)
            binding.blue.progress = Color.blue(sample)
        }

        fun validate() {
            val valid = ThemeUtils.parseHex(input) != null
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = valid
            binding.hexField.error = if (valid) null else getString(R.string.theme_invalid)
        }

        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val color = Color.rgb(binding.red.progress, binding.green.progress, binding.blue.progress)
                binding.hexInput.setText(ThemeUtils.hex(color))
                binding.hexInput.setSelection(binding.hexInput.length())
            }
        }
        listOf(binding.red, binding.green, binding.blue).forEach { it.setOnSeekBarChangeListener(listener) }
        binding.hexInput.setText(input)
        binding.hexInput.doAfterTextChanged { text ->
            input = text.toString()
            ThemeUtils.parseHex(input)?.let {
                sample = it
                render()
            }
            validate()
        }
        render()
        dialog.setOnShowListener { validate() }
        return dialog
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(COLOR, sample)
        outState.putString("input", input)
    }
}
