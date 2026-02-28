package com.yourcompany.billing.farmer.ui.overview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.yourcompany.billing.BillingApp
import com.yourcompany.billing.MainActivity
import com.yourcompany.billing.databinding.FragmentOverviewBinding
import com.yourcompany.billing.farmer.ui.common.CropSummaryAdapter
import com.yourcompany.billing.farmer.util.Formatters
import kotlinx.coroutines.launch

class OverviewFragment : Fragment() {
    private var _binding: FragmentOverviewBinding? = null
    private val binding get() = _binding!!

    private val adapter by lazy {
        CropSummaryAdapter(
            onClick = { summary ->
                (activity as? MainActivity)?.openCropDetail(summary.crop.id)
            },
            showTapHint = true
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOverviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvCrops.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCrops.adapter = adapter

        val repository = (requireActivity().application as BillingApp).farmerContainer.repository

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.observeOverview().collect { overview ->
                    binding.tvTotalInvestment.text = Formatters.currency(overview.totalInvestment)
                    binding.tvTotalDebt.text = Formatters.currency(overview.totalDebt)
                    binding.tvTotalInterest.text = Formatters.currency(overview.totalInterest)
                    binding.tvTotalIncome.text = Formatters.currency(overview.totalIncome)
                    binding.tvNetResult.text = Formatters.netLabel(requireContext(), overview.netResult)
                    binding.tvNetResult.setTextColor(
                        androidx.core.content.ContextCompat.getColor(
                            requireContext(),
                            if (overview.netResult >= 0) com.yourcompany.billing.R.color.colorSuccess else com.yourcompany.billing.R.color.colorDanger
                        )
                    )

                    adapter.submitList(overview.crops)
                    binding.tvEmpty.visibility = if (overview.crops.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

