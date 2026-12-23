package com.themarto.chessclock.select_theme

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.themarto.chessclock.R
import com.themarto.chessclock.databinding.FragmentThemesBinding
import com.themarto.chessclock.utils.ViewUtils

class ThemesFragment : Fragment(R.layout.fragment_themes) {
    private val themes by activityViewModels<ThemesViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentThemesBinding.bind(view)
        ViewUtils.handleInsets(view)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        val adapter = ThemeListAdapter(themes::select) { key ->
            val action = ThemesFragmentDirections.actionThemesFragmentToEditThemeFragment()
            action.customThemeId = key.id
            findNavController().navigate(action)
        }
        binding.list.adapter = adapter
        binding.create.isEnabled = false
        binding.create.setOnClickListener {
            findNavController().navigate(ThemesFragmentDirections.actionThemesFragmentToEditThemeFragment())
        }
        themes.loadFailed.observe(viewLifecycleOwner) {
            if (it) com.google.android.material.snackbar.Snackbar.make(
                view, R.string.theme_error, com.google.android.material.snackbar.Snackbar.LENGTH_LONG
            ).show()
        }
        themes.state.observe(viewLifecycleOwner) {
            adapter.show(it)
            binding.create.isEnabled = true
        }
    }
}
