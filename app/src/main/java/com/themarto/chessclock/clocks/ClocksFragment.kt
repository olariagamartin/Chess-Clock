package com.themarto.chessclock.clocks

import android.content.res.ColorStateList
import androidx.fragment.app.activityViewModels
import com.themarto.chessclock.select_theme.ThemesViewModel
import android.content.Context
import android.content.DialogInterface
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.findNavController
import androidx.navigation.fragment.findNavController
import androidx.transition.ChangeBounds
import androidx.transition.TransitionManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.themarto.chessclock.R
import com.themarto.chessclock.databinding.FragmentClocksBinding
import com.themarto.chessclock.enums.ClockOrientation
import com.themarto.chessclock.utils.ClockFontSizePicker
import com.themarto.chessclock.utils.ViewUtils

class ClocksFragment : Fragment() {

    private val themes by activityViewModels<ThemesViewModel>()
    private var _binding: FragmentClocksBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ClocksViewModel
    private lateinit var clockSound: MediaPlayer
    private lateinit var timeUpSound: MediaPlayer

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentClocksBinding.inflate(inflater, container, false)
        clockSound = MediaPlayer.create(requireContext(), R.raw.chess_clock_sound)
        timeUpSound = MediaPlayer.create(context, R.raw.time_up_sound)
        val application = requireActivity().application
        val factory = ClocksViewModelFactory(application)
        viewModel = ViewModelProvider(this, factory).get(ClocksViewModel::class.java)
        viewModel.checkUpdatedPref()

        observeViewModel()

        setupUIActions()
        ViewUtils.handleInsets(binding.clock1Container)
        ViewUtils.handleInsets(binding.clock2Container)
        activity?.window?.let {
            WindowInsetsControllerCompat(it, binding.root).isAppearanceLightStatusBars = false
        }

        themes.state.observe(viewLifecycleOwner) { state ->
            val palette = state.active.palette
            binding.clock1Container.setBackgroundColor(palette.top)
            with(binding.clock1) {
                textViewClock.setTextColor(palette.topText)
                textViewHint.setTextColor(palette.topText)
                textMovementsCount.setTextColor(palette.topText)
                alertTimeIcon.imageTintList = ColorStateList.valueOf(palette.topText)
            }
            binding.clock2Container.setBackgroundColor(palette.bottom)
            with(binding.clock2) {
                textViewClock.setTextColor(palette.bottomText)
                textViewHint.setTextColor(palette.bottomText)
                textMovementsCount.setTextColor(palette.bottomText)
                alertTimeIcon.imageTintList = ColorStateList.valueOf(palette.bottomText)
            }
        }
        return binding.root
    }

    private fun observeViewModel () {
        viewModel.guidelinePercentage.observe(viewLifecycleOwner) {
            val changeBoundsTransition = ChangeBounds()
            changeBoundsTransition.duration = 200
            TransitionManager.beginDelayedTransition(binding.root, changeBoundsTransition)
            binding.guideline.setGuidelinePercent(it)
        }

        viewModel.timeLeftString1.observe(viewLifecycleOwner) {
            binding.clock1.textViewClock.text = it
        }

        viewModel.timeLeftString2.observe(viewLifecycleOwner) {
            binding.clock2.textViewClock.text = it
        }

        viewModel.navigateToSettings.observe(viewLifecycleOwner) {
            if (it == true) {
                navigateToSettings()
            }
        }

        viewModel.updateHintText.observe(viewLifecycleOwner) {
            binding.clock1.textViewHint.text = getString(R.string.paused_clock_hint)
            binding.clock2.textViewHint.text = getString(R.string.paused_clock_hint)
        }

        viewModel.showHintOne.observe(viewLifecycleOwner) {
            if (it == true) {
                binding.clock1.textViewHint.visibility = View.VISIBLE
            } else {
                binding.clock1.textViewHint.visibility = View.INVISIBLE
            }
        }

        viewModel.showHintTwo.observe(viewLifecycleOwner) {
            if (it == true) {
                binding.clock2.textViewHint.visibility = View.VISIBLE
            } else {
                binding.clock2.textViewHint.visibility = View.INVISIBLE
            }
        }

        viewModel.gamePaused.observe(viewLifecycleOwner) {
            if (it == true) {
                binding.actionPause.visibility = View.INVISIBLE
                binding.actionGoToSettings.visibility = View.VISIBLE
                binding.actionRestart.visibility = View.VISIBLE
            } else {
                binding.actionGoToSettings.visibility = View.INVISIBLE
                binding.actionRestart.visibility = View.INVISIBLE
                binding.actionPause.visibility = View.VISIBLE
            }
        }

        viewModel.playerOneMoves.observe(viewLifecycleOwner) {
            binding.clock1.textMovementsCount.text = it.toString()
        }

        viewModel.playerTwoMoves.observe(viewLifecycleOwner) {
            binding.clock2.textMovementsCount.text = it.toString()
        }

        viewModel.showAlertTimeOne.observe(viewLifecycleOwner) {
            if (it == true) {
                binding.clock1.alertTimeIcon.visibility = View.VISIBLE
            } else {
                binding.clock1.alertTimeIcon.visibility = View.INVISIBLE
            }
        }

        viewModel.showAlertTimeTwo.observe(viewLifecycleOwner) {
            if (it == true) {
                binding.clock2.alertTimeIcon.visibility = View.VISIBLE
            } else {
                binding.clock2.alertTimeIcon.visibility = View.INVISIBLE
            }
        }

        viewModel.timeUpPlayerOne.observe(viewLifecycleOwner) {
            binding.clock1.root.isClickable = false
            binding.clock2.root.isClickable = false
            binding.clock1.textViewHint.setText(R.string.time_up)
            binding.clock1.textViewHint.visibility = View.VISIBLE
        }

        viewModel.timeUpPlayerTwo.observe(viewLifecycleOwner) {
            binding.clock1.root.isClickable = false
            binding.clock2.root.isClickable = false
            binding.clock2.textViewHint.setText(R.string.time_up)
            binding.clock2.textViewHint.visibility = View.VISIBLE
        }

        viewModel.playClockSound.observe(viewLifecycleOwner) {
            if (it == true) {
                playClockSound()
                viewModel.donePlayingClockSound()
            }
        }

        viewModel.vibrate.observe(viewLifecycleOwner) {
            if (it == true) makeVibrate()
        }

        viewModel.playTimeUpSound.observe(viewLifecycleOwner) {
            if (it == true) {
                playTimeUpSound()
            }
        }

        viewModel.clockFontSize.observe(viewLifecycleOwner) { fontSize ->
            when (fontSize) {
                ClockFontSizePicker.FontSize.SMALL.name -> {
                    binding.clock1.textViewClock.textSize = 60f
                    binding.clock2.textViewClock.textSize = 60f
                }
                ClockFontSizePicker.FontSize.MEDIUM.name -> {
                    binding.clock1.textViewClock.textSize = 80f
                    binding.clock2.textViewClock.textSize = 80f
                }
                ClockFontSizePicker.FontSize.LARGE.name -> {
                    binding.clock1.textViewClock.textSize = 100f
                    binding.clock2.textViewClock.textSize = 100f
                }
            }
        }

        viewModel.clockOrientation.observe(viewLifecycleOwner) { orientation ->
            updateClockOrientation(orientation)
        }
    }

    private var currentOrientation: String = ClockOrientation.OPPOSITE.name

    private fun updateClockOrientation(orientation: String) {
        currentOrientation = orientation
        binding.clock1Container.post {
            applyClockOrientation()
        }
    }

    private fun applyClockOrientation() {
        if (_binding == null) return
        val containerWidth = binding.clock1Container.width
        val containerHeight = binding.clock1Container.height

        if (containerWidth <= 0 || containerHeight <= 0) return

        val isSideOrientation = currentOrientation == ClockOrientation.LEFT.name || currentOrientation == ClockOrientation.RIGHT.name

        val p1 = binding.clock1.root.layoutParams
        val p2 = binding.clock2.root.layoutParams

        if (isSideOrientation) {
            p1.width = containerHeight
            p1.height = containerWidth
            p2.width = containerHeight
            p2.height = containerWidth
        } else {
            p1.width = ViewGroup.LayoutParams.MATCH_PARENT
            p1.height = ViewGroup.LayoutParams.MATCH_PARENT
            p2.width = ViewGroup.LayoutParams.MATCH_PARENT
            p2.height = ViewGroup.LayoutParams.MATCH_PARENT
        }

        binding.clock1.root.layoutParams = p1
        binding.clock2.root.layoutParams = p2

        binding.clock1Container.rotation = 0f
        binding.clock2Container.rotation = 0f

        when (currentOrientation) {
            ClockOrientation.OPPOSITE.name -> {
                binding.clock1.root.rotation = 180f
                binding.clock2.root.rotation = 0f
            }
            ClockOrientation.LEFT.name -> {
                binding.clock1.root.rotation = 90f
                binding.clock2.root.rotation = 90f
            }
            ClockOrientation.RIGHT.name -> {
                binding.clock1.root.rotation = 270f
                binding.clock2.root.rotation = 270f
            }
        }
    }

    private fun setupUIActions () {
        binding.clock1.root.setOnClickListener {
            viewModel.onClickClock1()
        }

        binding.clock2.root.setOnClickListener {
            viewModel.onClickClock2()
        }

        binding.actionPause.setOnClickListener {
            viewModel.onClickPause()
        }

        binding.actionRestart.setOnClickListener {
            resetClocksAlertDialog()
        }

        binding.actionGoToSettings.setOnClickListener {
            viewModel.goToSettingsAction()
        }
    }

    private fun playClockSound() {
        if (clockSound.isPlaying) {
            clockSound.pause()
            clockSound.seekTo(0)
        }
        clockSound.start()
    }

    private fun playTimeUpSound() {
        if (timeUpSound.isPlaying) {
            timeUpSound.pause()
            timeUpSound.seekTo(0)
        }
        timeUpSound.start()
    }

    @Suppress("DEPRECATION")
    private fun makeVibrate() {
        val vibrator = requireActivity().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.cancel() // cancel any other current vibration
            vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(500)
        }
    }

    private fun resetClocksAlertDialog() {
        val restartBuilder = MaterialAlertDialogBuilder(requireContext())
        restartBuilder.apply {
            setTitle(R.string.reset_timer_title)
            setPositiveButton(R.string.reset_button, DialogInterface.OnClickListener { _, _ ->
                resetTimer()
            })
            setNegativeButton(R.string.cancel_button, DialogInterface.OnClickListener { _, _ ->
                // nothing
            })
        }.create().show()
    }

    private fun resetTimer() {
        val navController: NavController = requireActivity().findNavController(R.id.navHostFragment)
        navController.run {
            popBackStack()
            navigate(R.id.clocksFragment)
        }
    }

    private fun navigateToSettings() {
        val action = ClocksFragmentDirections.actionClocksFragmentToClockListFragment()
        this.findNavController().navigate(action)
        viewModel.onSettingsNavigated()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
