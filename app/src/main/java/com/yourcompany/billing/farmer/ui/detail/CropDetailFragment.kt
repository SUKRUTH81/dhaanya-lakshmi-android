package com.yourcompany.billing.farmer.ui.detail

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.yourcompany.billing.BillingApp
import com.yourcompany.billing.R
import com.yourcompany.billing.databinding.DialogAddIncomeBinding
import com.yourcompany.billing.databinding.DialogAddInvestmentBinding
import com.yourcompany.billing.databinding.DialogAddLoanBinding
import com.yourcompany.billing.databinding.DialogAddLoanPaymentBinding
import com.yourcompany.billing.databinding.FragmentCropDetailBinding
import com.yourcompany.billing.farmer.domain.CropDetailState
import com.yourcompany.billing.farmer.ui.common.IncomeAdapter
import com.yourcompany.billing.farmer.ui.common.InvestmentAdapter
import com.yourcompany.billing.farmer.ui.common.LoanPaymentAdapter
import com.yourcompany.billing.farmer.ui.common.LoanSnapshotAdapter
import com.yourcompany.billing.farmer.util.DateUtils
import com.yourcompany.billing.farmer.util.Formatters
import kotlinx.coroutines.launch

class CropDetailFragment : Fragment() {
    companion object {
        private const val ARG_CROP_ID = "crop_id"

        fun newInstance(cropId: Long): CropDetailFragment {
            return CropDetailFragment().apply {
                arguments = bundleOf(ARG_CROP_ID to cropId)
            }
        }
    }

    private var _binding: FragmentCropDetailBinding? = null
    private val binding get() = _binding!!

    private val cropId: Long by lazy { requireArguments().getLong(ARG_CROP_ID) }

    private val investmentAdapter = InvestmentAdapter()
    private val loanAdapter = LoanSnapshotAdapter()
    private val loanPaymentAdapter = LoanPaymentAdapter()
    private val incomeAdapter = IncomeAdapter()

    private var currentState: CropDetailState? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCropDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvInvestments.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLoans.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLoanPayments.layoutManager = LinearLayoutManager(requireContext())
        binding.rvIncome.layoutManager = LinearLayoutManager(requireContext())

        binding.rvInvestments.adapter = investmentAdapter
        binding.rvLoans.adapter = loanAdapter
        binding.rvLoanPayments.adapter = loanPaymentAdapter
        binding.rvIncome.adapter = incomeAdapter

        binding.rvInvestments.isNestedScrollingEnabled = false
        binding.rvLoans.isNestedScrollingEnabled = false
        binding.rvLoanPayments.isNestedScrollingEnabled = false
        binding.rvIncome.isNestedScrollingEnabled = false

        binding.btnAddInvestment.setOnClickListener { showInvestmentDialog() }
        binding.btnAddLoan.setOnClickListener { showLoanDialog() }
        binding.btnAddLoanPayment.setOnClickListener { showLoanPaymentDialog() }
        binding.btnAddIncome.setOnClickListener { showIncomeDialog() }

        val repository = (requireActivity().application as BillingApp).farmerContainer.repository

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.observeCropDetail(cropId).collect { state ->
                    currentState = state
                    render(state)
                }
            }
        }
    }

    private fun render(state: CropDetailState) {
        val summary = state.summary
        if (summary == null) {
            binding.tvCropName.text = getString(R.string.crop_not_found)
            return
        }

        binding.tvCropName.text = summary.crop.cropName
        binding.tvSeason.text = summary.crop.season
        binding.tvInvestment.text = Formatters.currency(summary.totalInvestment)
        binding.tvTotalLoanTaken.text = Formatters.currency(summary.totalLoanTaken)
        binding.tvDebt.text = Formatters.currency(summary.outstandingDebt)
        binding.tvInterest.text = Formatters.currency(summary.outstandingInterest)
        binding.tvIncome.text = Formatters.currency(summary.totalIncome)
        binding.tvNet.text = Formatters.netLabel(requireContext(), summary.netResult)
        binding.tvNet.setTextColor(
            androidx.core.content.ContextCompat.getColor(
                requireContext(),
                if (summary.netResult >= 0) R.color.colorSuccess else R.color.colorDanger
            )
        )

        investmentAdapter.submitList(state.investments)
        loanAdapter.submitList(state.loanSnapshots)
        loanPaymentAdapter.submitList(state.loanPayments)
        incomeAdapter.submitList(state.income)
    }

    private fun showInvestmentDialog() {
        val state = currentState ?: return
        val categories = state.categories.map { it.categoryName }.ifEmpty {
            listOf("Seeds", "Pesticides", "Baby Plants", "Fertilizers", "Labour", "Machinery", "Others")
        }

        val dialogBinding = DialogAddInvestmentBinding.inflate(layoutInflater)
        var selectedDate = DateUtils.todayEpochDay()

        dialogBinding.tvDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)
        dialogBinding.spinnerCategory.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )

        dialogBinding.btnPickDate.setOnClickListener {
            val (year, month, day) = DateUtils.toYearMonthDay(selectedDate)
            DatePickerDialog(requireContext(), { _, y, m, d ->
                selectedDate = DateUtils.toEpochDay(y, m, d)
                dialogBinding.tvDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)
            }, year, month, day).show()
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.add_investment)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val category = dialogBinding.spinnerCategory.selectedItem?.toString().orEmpty()
                val custom = dialogBinding.etCustomCategory.text?.toString().orEmpty().trim()
                val amount = dialogBinding.etAmount.text?.toString().orEmpty().toDoubleOrNull()
                val notes = dialogBinding.etNotes.text?.toString().orEmpty()

                if (amount == null || amount <= 0) {
                    Toast.makeText(requireContext(), R.string.invalid_amount, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val finalCategory = if (category.equals("Others", ignoreCase = true) && custom.isNotBlank()) {
                    custom
                } else {
                    category
                }

                if (finalCategory.isBlank()) {
                    Toast.makeText(requireContext(), R.string.select_category, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewLifecycleOwner.lifecycleScope.launch {
                    val repository = (requireActivity().application as BillingApp).farmerContainer.repository
                    if (custom.isNotBlank()) repository.addCustomCategory(custom)
                    repository.addInvestment(cropId, finalCategory, amount, selectedDate, notes)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showLoanDialog() {
        val dialogBinding = DialogAddLoanBinding.inflate(layoutInflater)
        var selectedDate = DateUtils.todayEpochDay()
        val sources = resources.getStringArray(R.array.loan_source_options).toList()

        dialogBinding.tvDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)
        dialogBinding.spinnerSource.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            sources
        )

        dialogBinding.btnPickDate.setOnClickListener {
            val (year, month, day) = DateUtils.toYearMonthDay(selectedDate)
            DatePickerDialog(requireContext(), { _, y, m, d ->
                selectedDate = DateUtils.toEpochDay(y, m, d)
                dialogBinding.tvDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)
            }, year, month, day).show()
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.add_loan)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val selectedSource = dialogBinding.spinnerSource.selectedItem?.toString().orEmpty()
                val customSource = dialogBinding.etCustomSource.text?.toString().orEmpty().trim()
                val source = if (selectedSource == getString(R.string.custom_source_option) && customSource.isNotBlank()) {
                    customSource
                } else {
                    selectedSource
                }

                val principal = dialogBinding.etPrincipal.text?.toString().orEmpty().toDoubleOrNull()
                val rate = dialogBinding.etRate.text?.toString().orEmpty().toDoubleOrNull()

                if (source.isBlank()) {
                    Toast.makeText(requireContext(), R.string.enter_loan_source, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (principal == null || principal <= 0 || rate == null || rate < 0) {
                    Toast.makeText(requireContext(), R.string.invalid_loan_input, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewLifecycleOwner.lifecycleScope.launch {
                    val repository = (requireActivity().application as BillingApp).farmerContainer.repository
                    repository.addLoan(cropId, source, principal, rate, selectedDate)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showLoanPaymentDialog() {
        val state = currentState ?: return
        val openLoans = state.loanSnapshots.filter { !it.isClosed }
        if (openLoans.isEmpty()) {
            Toast.makeText(requireContext(), R.string.no_open_loans, Toast.LENGTH_SHORT).show()
            return
        }

        val dialogBinding = DialogAddLoanPaymentBinding.inflate(layoutInflater)
        var selectedDate = DateUtils.todayEpochDay()

        val loanLabels = openLoans.map { loan ->
            "${loan.loan.source} - ${Formatters.currency(loan.outstandingPrincipal)}"
        }
        dialogBinding.spinnerLoan.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            loanLabels
        )

        dialogBinding.tvDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)
        dialogBinding.btnPickDate.setOnClickListener {
            val (year, month, day) = DateUtils.toYearMonthDay(selectedDate)
            DatePickerDialog(requireContext(), { _, y, m, d ->
                selectedDate = DateUtils.toEpochDay(y, m, d)
                dialogBinding.tvDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)
            }, year, month, day).show()
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.record_loan_payment)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val amount = dialogBinding.etAmount.text?.toString().orEmpty().toDoubleOrNull()
                val incomeSource = dialogBinding.etIncomeSource.text?.toString().orEmpty().trim()
                val note = dialogBinding.etNotes.text?.toString().orEmpty()
                val loanPosition = dialogBinding.spinnerLoan.selectedItemPosition

                if (amount == null || amount <= 0 || loanPosition !in openLoans.indices) {
                    Toast.makeText(requireContext(), R.string.invalid_payment_input, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewLifecycleOwner.lifecycleScope.launch {
                    val repository = (requireActivity().application as BillingApp).farmerContainer.repository
                    repository.addLoanPayment(
                        loanId = openLoans[loanPosition].loan.id,
                        amount = amount,
                        paymentDate = selectedDate,
                        incomeSource = incomeSource.ifBlank { getString(R.string.default_income_source) },
                        note = note
                    )
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showIncomeDialog() {
        val dialogBinding = DialogAddIncomeBinding.inflate(layoutInflater)
        var selectedDate = DateUtils.todayEpochDay()

        val sources = resources.getStringArray(R.array.income_source_options).toList()
        dialogBinding.spinnerSource.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            sources
        )

        dialogBinding.tvDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)
        dialogBinding.btnPickDate.setOnClickListener {
            val (year, month, day) = DateUtils.toYearMonthDay(selectedDate)
            DatePickerDialog(requireContext(), { _, y, m, d ->
                selectedDate = DateUtils.toEpochDay(y, m, d)
                dialogBinding.tvDate.text = DateUtils.toDisplayDate(requireContext(), selectedDate)
            }, year, month, day).show()
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.add_income)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val amount = dialogBinding.etAmount.text?.toString().orEmpty().toDoubleOrNull()
                val source = dialogBinding.spinnerSource.selectedItem?.toString().orEmpty()
                val note = dialogBinding.etNotes.text?.toString().orEmpty()

                if (amount == null || amount <= 0) {
                    Toast.makeText(requireContext(), R.string.invalid_amount, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewLifecycleOwner.lifecycleScope.launch {
                    val repository = (requireActivity().application as BillingApp).farmerContainer.repository
                    repository.addIncome(cropId, amount, selectedDate, source, note)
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

