package com.yourcompany.billing.presentation.ui.sales

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.yourcompany.billing.R
import com.yourcompany.billing.data.local.entity.Sale
import com.yourcompany.billing.data.local.relation.SaleItemWithProduct
import com.yourcompany.billing.databinding.DialogSalesFiltersBinding
import com.yourcompany.billing.databinding.FragmentSalesBinding
import com.yourcompany.billing.presentation.adapter.SalesAdapter
import com.yourcompany.billing.presentation.viewmodel.BillingViewModelFactory
import com.yourcompany.billing.presentation.viewmodel.SalesViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SalesFragment : Fragment() {
    private var _binding: FragmentSalesBinding? = null
    private val binding get() = _binding!!

    private lateinit var salesViewModel: SalesViewModel
    private lateinit var salesAdapter: SalesAdapter

    private var allSalesCache: List<Sale> = emptyList()
    private var baseSales: List<Sale> = emptyList()
    private var currentlyShownSales: List<Sale> = emptyList()
    private var saleItemsBySale: Map<Int, List<SaleItemWithProduct>> = emptyMap()
    private var filterMode: FilterMode = FilterMode.ALL
    private var advancedFilters = AdvancedFilters()

    private val paymentFilterValues by lazy {
        listOf(getString(R.string.payment_all), "Cash", "UPI", "Card")
    }

    private enum class FilterMode(val labelRes: Int) {
        ALL(R.string.filter_all),
        YESTERDAY(R.string.filter_yesterday),
        TODAY(R.string.today),
        DAYS_7(R.string.week),
        DAYS_15(R.string.filter_15_days),
        DAYS_30(R.string.month),
        DAYS_90(R.string.filter_90_days),
        THIS_YEAR(R.string.filter_year)
    }

    private data class AdvancedFilters(
        val saleId: Int? = null,
        val paymentMethod: String? = null,
        val productQuery: String = "",
        val categoryQuery: String = "",
        val minTotal: Double? = null,
        val maxTotal: Double? = null,
        val startDateMillis: Long? = null,
        val endDateMillis: Long? = null
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSalesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val factory = BillingViewModelFactory(requireActivity().application)
        salesViewModel = ViewModelProvider(this, factory)[SalesViewModel::class.java]

        salesAdapter = SalesAdapter(onSaleClicked = { sale -> showTransactionDetails(sale) })
        binding.recyclerSales.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = salesAdapter
        }

        styleChart()
        wireQuickFilters()
        binding.buttonAdvancedFilters.setOnClickListener { showAdvancedFiltersDialog() }
        setFilterSelection(filterMode)

        salesViewModel.allSales.observe(viewLifecycleOwner) { sales ->
            allSalesCache = sales
            if (filterMode == FilterMode.ALL) {
                setBaseSales(sales)
            } else {
                loadSalesByCurrentQuickFilter()
            }
        }

        salesViewModel.filteredSales.observe(viewLifecycleOwner) { sales ->
            if (filterMode != FilterMode.ALL) {
                setBaseSales(sales)
            }
        }

        salesViewModel.saleItemsBySale.observe(viewLifecycleOwner) { map ->
            saleItemsBySale = map
            salesAdapter.submitSaleItems(map)
            applyAdvancedFiltersAndRender()
        }

        binding.buttonExportCsv.setOnClickListener {
            if (currentlyShownSales.isEmpty()) {
                Toast.makeText(requireContext(), R.string.no_sales_to_export, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            Toast.makeText(requireContext(), R.string.csv_export_started, Toast.LENGTH_SHORT).show()
            salesViewModel.exportDetailedSalesCsv(requireContext(), currentlyShownSales) { result ->
                activity?.runOnUiThread {
                    result.onSuccess { file ->
                        val uri = FileProvider.getUriForFile(
                            requireContext(),
                            requireContext().packageName + ".provider",
                            file
                        )
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(Intent.createChooser(intent, getString(R.string.share_csv)))
                    }
                    result.onFailure {
                        Toast.makeText(
                            requireContext(),
                            "${getString(R.string.csv_export_failed)}: ${it.message ?: "Unknown error"}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun wireQuickFilters() {
        binding.buttonAll.setOnClickListener { applyQuickFilter(FilterMode.ALL) }
        binding.buttonYesterday.setOnClickListener { applyQuickFilter(FilterMode.YESTERDAY) }
        binding.buttonToday.setOnClickListener { applyQuickFilter(FilterMode.TODAY) }
        binding.buttonWeek.setOnClickListener { applyQuickFilter(FilterMode.DAYS_7) }
        binding.button15Days.setOnClickListener { applyQuickFilter(FilterMode.DAYS_15) }
        binding.buttonMonth.setOnClickListener { applyQuickFilter(FilterMode.DAYS_30) }
        binding.button90Days.setOnClickListener { applyQuickFilter(FilterMode.DAYS_90) }
        binding.buttonYear.setOnClickListener { applyQuickFilter(FilterMode.THIS_YEAR) }
    }

    private fun openDatePicker(
        initialMillis: Long?,
        isStart: Boolean,
        onDatePicked: (millis: Long, label: String) -> Unit
    ) {
        val calendar = Calendar.getInstance()
        if (initialMillis != null) {
            calendar.timeInMillis = initialMillis
        }

        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    if (isStart) {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    } else {
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }
                }

                val label = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(picked.timeInMillis))
                onDatePicked(picked.timeInMillis, label)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showAdvancedFiltersDialog() {
        val dialogBinding = DialogSalesFiltersBinding.inflate(layoutInflater)

        dialogBinding.spinnerPaymentFilter.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            paymentFilterValues
        )

        dialogBinding.editSaleIdFilter.setText(advancedFilters.saleId?.toString().orEmpty())
        dialogBinding.editProductFilter.setText(advancedFilters.productQuery)
        dialogBinding.editCategoryFilter.setText(advancedFilters.categoryQuery)
        dialogBinding.editMinTotalFilter.setText(advancedFilters.minTotal?.toString().orEmpty())
        dialogBinding.editMaxTotalFilter.setText(advancedFilters.maxTotal?.toString().orEmpty())

        val paymentIndex = paymentFilterValues.indexOfFirst {
            it.equals(advancedFilters.paymentMethod ?: getString(R.string.payment_all), ignoreCase = true)
        }.takeIf { it >= 0 } ?: 0
        dialogBinding.spinnerPaymentFilter.setSelection(paymentIndex, false)

        var selectedStartDate = advancedFilters.startDateMillis
        var selectedEndDate = advancedFilters.endDateMillis

        dialogBinding.buttonStartDate.text = selectedStartDate?.let(::formatDateOnly)
            ?: getString(R.string.select_start_date)
        dialogBinding.buttonEndDate.text = selectedEndDate?.let(::formatDateOnly)
            ?: getString(R.string.select_end_date)

        dialogBinding.buttonStartDate.setOnClickListener {
            openDatePicker(selectedStartDate, isStart = true) { millis, label ->
                selectedStartDate = millis
                dialogBinding.buttonStartDate.text = label
            }
        }

        dialogBinding.buttonEndDate.setOnClickListener {
            openDatePicker(selectedEndDate, isStart = false) { millis, label ->
                selectedEndDate = millis
                dialogBinding.buttonEndDate.text = label
            }
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.advanced_filters)
            .setView(dialogBinding.root)
            .setNegativeButton(android.R.string.cancel, null)
            .setNeutralButton(R.string.clear_filters, null)
            .setPositiveButton(R.string.apply_filters, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val minTotal = dialogBinding.editMinTotalFilter.text?.toString()?.trim()?.toDoubleOrNull()
                val maxTotal = dialogBinding.editMaxTotalFilter.text?.toString()?.trim()?.toDoubleOrNull()

                if (minTotal != null && maxTotal != null && minTotal > maxTotal) {
                    Toast.makeText(requireContext(), R.string.invalid_total_range, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (selectedStartDate != null && selectedEndDate != null && selectedStartDate!! > selectedEndDate!!) {
                    Toast.makeText(requireContext(), R.string.invalid_date_range, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val selectedPayment = dialogBinding.spinnerPaymentFilter.selectedItem?.toString().orEmpty()
                advancedFilters = AdvancedFilters(
                    saleId = dialogBinding.editSaleIdFilter.text?.toString()?.trim()?.toIntOrNull(),
                    paymentMethod = selectedPayment.takeUnless { it == getString(R.string.payment_all) },
                    productQuery = dialogBinding.editProductFilter.text?.toString().orEmpty().trim(),
                    categoryQuery = dialogBinding.editCategoryFilter.text?.toString().orEmpty().trim(),
                    minTotal = minTotal,
                    maxTotal = maxTotal,
                    startDateMillis = selectedStartDate,
                    endDateMillis = selectedEndDate
                )
                applyAdvancedFiltersAndRender()
                dialog.dismiss()
            }

            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                advancedFilters = AdvancedFilters()
                applyAdvancedFiltersAndRender()
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun applyQuickFilter(mode: FilterMode) {
        filterMode = mode
        setFilterSelection(mode)
        if (mode == FilterMode.ALL) {
            setBaseSales(allSalesCache)
        } else {
            loadSalesByCurrentQuickFilter()
        }
        Toast.makeText(requireContext(), getString(R.string.sales_filter_applied, getString(mode.labelRes)), Toast.LENGTH_SHORT).show()
    }

    private fun setFilterSelection(selected: FilterMode) {
        val selectedColor = ContextCompat.getColor(requireContext(), R.color.colorPrimary)
        val defaultColor = ContextCompat.getColor(requireContext(), R.color.colorTextSecondary)

        val map = mapOf(
            FilterMode.ALL to binding.buttonAll,
            FilterMode.YESTERDAY to binding.buttonYesterday,
            FilterMode.TODAY to binding.buttonToday,
            FilterMode.DAYS_7 to binding.buttonWeek,
            FilterMode.DAYS_15 to binding.button15Days,
            FilterMode.DAYS_30 to binding.buttonMonth,
            FilterMode.DAYS_90 to binding.button90Days,
            FilterMode.THIS_YEAR to binding.buttonYear
        )

        map.forEach { (mode, button) ->
            val isSelected = mode == selected
            button.strokeColor = android.content.res.ColorStateList.valueOf(if (isSelected) selectedColor else defaultColor)
            button.setTextColor(if (isSelected) selectedColor else defaultColor)
        }
    }

    private fun loadSalesByCurrentQuickFilter() {
        val now = System.currentTimeMillis()
        val startCalendar = Calendar.getInstance()
        val endCalendar = Calendar.getInstance()

        when (filterMode) {
            FilterMode.ALL -> return
            FilterMode.YESTERDAY -> {
                startCalendar.add(Calendar.DAY_OF_YEAR, -1)
                startCalendar.set(Calendar.HOUR_OF_DAY, 0)
                startCalendar.set(Calendar.MINUTE, 0)
                startCalendar.set(Calendar.SECOND, 0)
                startCalendar.set(Calendar.MILLISECOND, 0)

                endCalendar.add(Calendar.DAY_OF_YEAR, -1)
                endCalendar.set(Calendar.HOUR_OF_DAY, 23)
                endCalendar.set(Calendar.MINUTE, 59)
                endCalendar.set(Calendar.SECOND, 59)
                endCalendar.set(Calendar.MILLISECOND, 999)

                salesViewModel.loadSalesInRange(startCalendar.timeInMillis, endCalendar.timeInMillis)
                return
            }
            FilterMode.TODAY -> {
                startCalendar.set(Calendar.HOUR_OF_DAY, 0)
                startCalendar.set(Calendar.MINUTE, 0)
                startCalendar.set(Calendar.SECOND, 0)
                startCalendar.set(Calendar.MILLISECOND, 0)
            }
            FilterMode.DAYS_7 -> startCalendar.add(Calendar.DAY_OF_YEAR, -7)
            FilterMode.DAYS_15 -> startCalendar.add(Calendar.DAY_OF_YEAR, -15)
            FilterMode.DAYS_30 -> startCalendar.add(Calendar.DAY_OF_YEAR, -30)
            FilterMode.DAYS_90 -> startCalendar.add(Calendar.DAY_OF_YEAR, -90)
            FilterMode.THIS_YEAR -> {
                startCalendar.set(Calendar.MONTH, Calendar.JANUARY)
                startCalendar.set(Calendar.DAY_OF_MONTH, 1)
                startCalendar.set(Calendar.HOUR_OF_DAY, 0)
                startCalendar.set(Calendar.MINUTE, 0)
                startCalendar.set(Calendar.SECOND, 0)
                startCalendar.set(Calendar.MILLISECOND, 0)
            }
        }

        salesViewModel.loadSalesInRange(startCalendar.timeInMillis, now)
    }

    private fun setBaseSales(sales: List<Sale>) {
        baseSales = sales
        salesViewModel.loadSaleItemsForSales(sales.map { it.id })
        applyAdvancedFiltersAndRender()
    }

    private fun applyAdvancedFiltersAndRender() {
        val saleIdFilter = advancedFilters.saleId
        val paymentFilter = advancedFilters.paymentMethod
        val productQuery = advancedFilters.productQuery
        val categoryQuery = advancedFilters.categoryQuery
        val minTotal = advancedFilters.minTotal
        val maxTotal = advancedFilters.maxTotal
        val startDateMillis = advancedFilters.startDateMillis
        val endDateMillis = advancedFilters.endDateMillis

        val filtered = baseSales.filter { sale ->
            val saleItems = saleItemsBySale[sale.id].orEmpty()

            val matchesSaleId = saleIdFilter == null || sale.id == saleIdFilter
            val matchesPayment = paymentFilter == null ||
                sale.paymentMethod.orEmpty().equals(paymentFilter, ignoreCase = true)

            val matchesMinTotal = minTotal == null || sale.totalAmount >= minTotal
            val matchesMaxTotal = maxTotal == null || sale.totalAmount <= maxTotal

            val matchesStartDate = startDateMillis == null || sale.date >= startDateMillis
            val matchesEndDate = endDateMillis == null || sale.date <= endDateMillis

            val matchesProduct = if (productQuery.isBlank()) {
                true
            } else {
                saleItems.any {
                    it.product.name.contains(productQuery, ignoreCase = true)
                }
            }

            val matchesCategory = if (categoryQuery.isBlank()) {
                true
            } else {
                saleItems.any {
                    it.product.category.orEmpty().contains(categoryQuery, ignoreCase = true)
                }
            }

            matchesSaleId && matchesPayment && matchesMinTotal && matchesMaxTotal &&
                matchesStartDate && matchesEndDate && matchesProduct && matchesCategory
        }

        renderSales(filtered)
    }

    private fun renderSales(sales: List<Sale>) {
        currentlyShownSales = sales
        salesAdapter.submitList(sales)
        updateSummary(sales)
        updateChart(sales)
    }

    private fun showTransactionDetails(sale: Sale) {
        val lines = saleItemsBySale[sale.id].orEmpty()
        if (lines.isEmpty()) {
            AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.transaction_details_title, sale.id))
                .setMessage(getString(R.string.transaction_details_empty))
                .setPositiveButton(android.R.string.ok, null)
                .show()
            return
        }

        val body = buildString {
            lines.forEach { item ->
                val category = item.product.category.orEmpty().ifBlank { "General" }
                val qty = item.saleItem.quantity
                val unit = item.saleItem.priceAtSale
                val line = qty * unit
                append("${item.product.name}  |  $category\n")
                append("Qty: $qty  Unit: ${formatCurrency(unit)}  Line: ${formatCurrency(line)}\n\n")
            }
        }.trim()

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.transaction_details_title, sale.id))
            .setMessage(body)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun formatCurrency(value: Double): String {
        return String.format(Locale.getDefault(), "$ %.2f", value)
    }

    private fun formatDateOnly(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(millis))
    }

    private fun updateSummary(sales: List<Sale>) {
        val total = sales.sumOf { it.totalAmount }
        val count = sales.size
        val avg = if (count == 0) 0.0 else total / count

        binding.textRangeTotal.text = getString(R.string.price_format, total)
        binding.textSalesCount.text = count.toString()
        binding.textAverageSale.text = getString(R.string.price_format, avg)
    }

    private fun styleChart() {
        binding.barChart.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setNoDataText("No sales in selected range")
            setDrawGridBackground(false)
            setFitBars(true)
            setScaleEnabled(false)
            axisRight.isEnabled = false
            axisLeft.textColor = ContextCompat.getColor(requireContext(), R.color.colorTextSecondary)

            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            xAxis.textColor = ContextCompat.getColor(requireContext(), R.color.colorTextSecondary)
            xAxis.labelRotationAngle = -20f
            xAxis.granularity = 1f
        }
    }

    private fun updateChart(sales: List<Sale>) {
        if (sales.isEmpty()) {
            binding.barChart.clear()
            return
        }

        val grouped = sales.groupBy {
            val day = Calendar.getInstance().apply { timeInMillis = it.date }
            "%02d/%02d".format(day.get(Calendar.DAY_OF_MONTH), day.get(Calendar.MONTH) + 1)
        }

        val sorted = grouped.entries.toList().sortedBy { entry ->
            val parts = entry.key.split("/")
            val day = parts[0].toIntOrNull() ?: 0
            val month = parts[1].toIntOrNull() ?: 0
            month * 100 + day
        }

        val labels = sorted.map { it.key }
        val entries = sorted.mapIndexed { index, entry ->
            val amount = entry.value.sumOf { it.totalAmount }
            BarEntry(index.toFloat(), amount.toFloat())
        }

        val dataSet = BarDataSet(entries, getString(R.string.sales_chart_label)).apply {
            colors = listOf(
                ContextCompat.getColor(requireContext(), R.color.colorPrimary),
                ContextCompat.getColor(requireContext(), R.color.colorSecondary)
            )
            valueTextColor = ContextCompat.getColor(requireContext(), R.color.colorTextPrimary)
            valueTextSize = 10f
        }

        val data = BarData(dataSet).apply {
            barWidth = 0.58f
        }

        binding.barChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        binding.barChart.data = data
        binding.barChart.animateY(500, Easing.EaseOutQuad)
        binding.barChart.invalidate()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
