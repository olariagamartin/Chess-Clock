package com.themarto.chessclock.donations

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.themarto.chessclock.R
import com.themarto.chessclock.databinding.FragmentDonationsBinding
import com.themarto.chessclock.utils.ViewUtils

class DonationsFragment : Fragment() {

    private var _binding: FragmentDonationsBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: DonationsViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonationsBinding.inflate(inflater, container, false)
        viewModel = ViewModelProvider(this)[DonationsViewModel::class.java]

        setupUI()
        observeViewModel()

        ViewUtils.handleInsets(binding.root)
        return binding.root
    }

    private fun setupUI() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }

        binding.candidateMasterTierContainer.setOnClickListener {
            viewModel.launchDonationFlow(requireActivity(), DonationsViewModel.SKU_CANDIDATE_MASTER)
        }

        binding.internationalMasterTierContainer.setOnClickListener {
            viewModel.launchDonationFlow(requireActivity(), DonationsViewModel.SKU_INTERNATIONAL_MASTER)
        }

        binding.grandmasterTierContainer.setOnClickListener {
            viewModel.launchDonationFlow(requireActivity(), DonationsViewModel.SKU_GRANDMASTER)
        }
    }

    private fun observeViewModel() {
        viewModel.productDetailsMap.observe(viewLifecycleOwner) { detailsMap ->
            detailsMap[DonationsViewModel.SKU_CANDIDATE_MASTER]?.oneTimePurchaseOfferDetails?.formattedPrice?.let { price ->
                binding.candidateMasterPrice.text = price
            }
            detailsMap[DonationsViewModel.SKU_INTERNATIONAL_MASTER]?.oneTimePurchaseOfferDetails?.formattedPrice?.let { price ->
                binding.internationalMasterPrice.text = price
            }
            detailsMap[DonationsViewModel.SKU_GRANDMASTER]?.oneTimePurchaseOfferDetails?.formattedPrice?.let { price ->
                binding.grandmasterPrice.text = price
            }
        }

        viewModel.purchaseSuccessEvent.observe(viewLifecycleOwner) { productId ->
            if (productId != null) {
                Toast.makeText(requireContext(), getString(R.string.donation_success_toast), Toast.LENGTH_LONG).show()
                viewModel.clearEvents()
            }
        }

        viewModel.errorEvent.observe(viewLifecycleOwner) { errorMsg ->
            if (!errorMsg.isNullOrEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_LONG).show()
                viewModel.clearEvents()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
