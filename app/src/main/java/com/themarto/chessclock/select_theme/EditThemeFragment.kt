package com.themarto.chessclock.select_theme

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.addCallback
import androidx.core.content.ContextCompat
import androidx.core.view.*
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.themarto.chessclock.R
import com.themarto.chessclock.databinding.*
import com.themarto.chessclock.select_theme.EditThemeViewModel.Status

class EditThemeFragment : Fragment(R.layout.fragment_edit_theme) {
    private val themes by activityViewModels<ThemesViewModel>()
    private val editor by viewModels<EditThemeViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentEditThemeBinding.bind(view)
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        if (editor.key != null) {
            binding.toolbar.setTitle(R.string.theme_edit)
            binding.delete.isVisible = true
            binding.delete.setOnClickListener {
                val dialog = MaterialAlertDialogBuilder(requireContext())
                    .setTitle(getString(R.string.theme_confirm, editor.changes.value?.name))
                    .setNegativeButton(R.string.cancel_button, null)
                    .setPositiveButton(R.string.delete_menu_item) { _, _ -> editor.delete() }
                if (themes.state.value?.selected == editor.key) {
                    dialog.setMessage(getString(R.string.theme_fallback, getString(R.string.theme_classic)))
                }
                dialog.show()
            }
        }
        binding.toolbar.setNavigationOnClickListener { close() }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) { close() }
        binding.preview.apply {
            footer.isVisible = false
            swap.isVisible = true
            swap.setOnClickListener { editor.swap() }
            val moves = getString(R.string.theme_moves, 0)
            topLabel.text = getString(R.string.theme_one) + "\n" + moves
            bottomLabel.text = getString(R.string.theme_two) + "\n" + moves
            val height = (92 * resources.displayMetrics.density).toInt()
            top.minimumHeight = height
            bottom.minimumHeight = height
        }
        setup(binding.upper, true, listOf(R.color.grey_800, R.color.deep_blue, R.color.blue_600,
            R.color.dark_blue, R.color.hot_pink, R.color.orange, R.color.grey_100))
        setup(binding.lower, false, listOf(R.color.grey_100, R.color.teal, R.color.aquamarine,
            R.color.salmon, R.color.yellow, R.color.lime_green, R.color.grey_800))
        binding.name.doAfterTextChanged {
            binding.nameField.error = null
            editor.rename(it.toString())
        }
        binding.save.setOnClickListener {
            if (binding.name.text.isNullOrBlank()) {
                binding.nameField.error = getString(R.string.theme_required)
                binding.name.requestFocus()
            } else editor.save()
        }
        editor.changes.observe(viewLifecycleOwner) {
            if (binding.name.text.toString() != it.name) binding.name.setText(it.name)
            binding.preview.render(ThemeUtils.customPalette(it.top, it.bottom))
            render(binding.upper, it.top)
            render(binding.lower, it.bottom)
        }
        editor.result.observe(viewLifecycleOwner) { status ->
            val enabled = status == Status.READY || status == Status.FAILED
            binding.delete.isEnabled = enabled && themes.state.value != null
            binding.save.isEnabled = enabled
            binding.name.isEnabled = enabled
            when (status) {
                Status.MISSING, Status.LOAD_ERROR -> {
                    val error = if (status == Status.MISSING) R.string.theme_missing else R.string.theme_error
                    Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                    findNavController().popBackStack()
                }
                Status.DONE -> findNavController().popBackStack()
                Status.FAILED -> Toast.makeText(requireContext(), R.string.theme_error, Toast.LENGTH_LONG).show()
                else -> Unit
            }
        }
        themes.state.observe(viewLifecycleOwner) {
            editor.start(it.active.palette)
            binding.delete.isEnabled = binding.save.isEnabled
        }
    }

    private fun setup(section: ThemeColorSectionBinding, top: Boolean, colors: List<Int>) {
        section.title.setText(if (top) R.string.theme_top else R.string.theme_bottom)
        colors.forEach { resource ->
            val color = ContextCompat.getColor(requireContext(), resource)
            val button = ThemeSwatchBinding.inflate(layoutInflater, section.choices, true).root
            button.tag = color
            button.contentDescription = getString(R.string.theme_color, section.title.text, ThemeUtils.hex(color))
            button.setOnClickListener { editor.color(top, color) }
        }
    }

    private fun render(section: ThemeColorSectionBinding, selected: Int) {
        section.hex.text = ThemeUtils.hex(selected)
        section.choices.children.forEach { view ->
            val color = view.tag as Int
            val button = view as ImageButton
            button.isSelected = color == selected
            button.setImageDrawable(GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
                val size = (38 * resources.displayMetrics.density).toInt()
                setSize(size, size)
                setStroke(if (button.isSelected) (2 * resources.displayMetrics.density).toInt() else 1,
                    if (button.isSelected) 0xFF212121.toInt() else 0x44000000)
            })
        }
    }

    private fun close() {
        if (editor.result.value == Status.WRITING) return
        if (!editor.dirty) {
            findNavController().popBackStack()
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.theme_discard_title)
            .setNegativeButton(R.string.cancel_button, null)
            .setPositiveButton(R.string.theme_discard) { _, _ -> findNavController().popBackStack() }
            .show()
    }
}
