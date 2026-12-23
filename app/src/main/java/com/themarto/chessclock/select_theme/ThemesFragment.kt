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
        val adapter = ThemeListAdapter { key ->
            themes.select(key)
            requireActivity().setTheme(ThemeUtils.getSelectedTheme(requireContext()))
        }
        binding.list.adapter = adapter
        themes.state.observe(viewLifecycleOwner) { adapter.show(it) }
    }
}
