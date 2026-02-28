package com.yourcompany.billing.farmer.ui.crops

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.yourcompany.billing.BillingApp
import com.yourcompany.billing.MainActivity
import com.yourcompany.billing.R
import com.yourcompany.billing.databinding.DialogAddCropBinding
import com.yourcompany.billing.databinding.FragmentCropsBinding
import com.yourcompany.billing.farmer.ui.common.CropSummaryAdapter
import com.yourcompany.billing.farmer.util.DateUtils
import kotlinx.coroutines.launch

class CropsFragment : Fragment() {
    private var _binding: FragmentCropsBinding? = null
    private val binding get() = _binding!!

    private val adapter by lazy {
        CropSummaryAdapter(
            onClick = { summary ->
                (activity as? MainActivity)?.openCropDetail(summary.crop.id)
            },
            showTapHint = false
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCropsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val repository = (requireActivity().application as BillingApp).farmerContainer.repository

        binding.rvCrops.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCrops.adapter = adapter

        binding.btnAddCrop.setOnClickListener {
            showAddCropDialog()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.observeOverview().collect { overview ->
                    adapter.submitList(overview.crops)
                    binding.tvEmpty.visibility = if (overview.crops.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun showAddCropDialog() {
        val dialogBinding = DialogAddCropBinding.inflate(layoutInflater)
        var selectedDate = DateUtils.todayEpochDay()

        dialogBinding.tvStartDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)

        val seasons = resources.getStringArray(R.array.season_options).toList()
        dialogBinding.spinnerSeason.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            seasons
        )

        dialogBinding.btnPickDate.setOnClickListener {
            val (year, month, day) = DateUtils.toYearMonthDay(selectedDate)
            DatePickerDialog(requireContext(), { _, y, m, d ->
                selectedDate = DateUtils.toEpochDay(y, m, d)
                dialogBinding.tvStartDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)
            }, year, month, day).show()
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.add_crop)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val cropName = dialogBinding.etCropName.text?.toString().orEmpty().trim()
                val season = dialogBinding.spinnerSeason.selectedItem?.toString().orEmpty()
                if (cropName.isBlank()) {
                    android.widget.Toast.makeText(requireContext(), R.string.enter_crop_name, android.widget.Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    val repository = (requireActivity().application as BillingApp).farmerContainer.repository
                    repository.addCrop(cropName, season, selectedDate)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

