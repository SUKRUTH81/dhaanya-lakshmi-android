package com.yourcompany.billing.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourcompany.billing.data.local.entity.Sale
import com.yourcompany.billing.data.local.relation.SaleItemWithProduct
import com.yourcompany.billing.data.repository.SalesRepository
import com.yourcompany.billing.utils.CsvExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class SalesViewModel(private val salesRepository: SalesRepository) : ViewModel() {
    val allSales: LiveData<List<Sale>> = salesRepository.getAllSales()

    private val _filteredSales = MutableLiveData<List<Sale>>(emptyList())
    val filteredSales: LiveData<List<Sale>> = _filteredSales

    private val _totalInRange = MutableLiveData<Double>(0.0)
    val totalInRange: LiveData<Double> = _totalInRange

    private val _saleItemsBySale = MutableLiveData<Map<Int, List<SaleItemWithProduct>>>(emptyMap())
    val saleItemsBySale: LiveData<Map<Int, List<SaleItemWithProduct>>> = _saleItemsBySale

    fun loadSalesInRange(start: Long, end: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val sales = salesRepository.getSalesBetween(start, end)
            val total = salesRepository.getTotalSalesBetween(start, end)
            _filteredSales.postValue(sales)
            _totalInRange.postValue(total)
        }
    }

    fun loadSaleItemsForSales(saleIds: List<Int>) {
        if (saleIds.isEmpty()) {
            _saleItemsBySale.value = emptyMap()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val map = mutableMapOf<Int, List<SaleItemWithProduct>>()
            saleIds.distinct().forEach { saleId ->
                map[saleId] = salesRepository.getSaleItemsWithProduct(saleId)
            }
            _saleItemsBySale.postValue(map)
        }
    }

    fun exportDetailedSalesCsv(
        context: Context,
        sales: List<Sale>,
        onComplete: (Result<File>) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val rows = salesRepository.getDetailedReportRows(sales)
                CsvExporter.exportDetailedSalesToCsv(context, rows)
            }.onSuccess {
                onComplete(Result.success(it))
            }.onFailure {
                onComplete(Result.failure(it))
            }
        }
    }
}
