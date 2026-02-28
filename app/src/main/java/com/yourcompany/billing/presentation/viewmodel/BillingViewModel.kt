package com.yourcompany.billing.presentation.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourcompany.billing.data.repository.BillingRepository
import com.yourcompany.billing.domain.model.CartItem
import com.yourcompany.billing.domain.model.SaleCompletionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BillingViewModel(private val billingRepository: BillingRepository) : ViewModel() {
    private val _saleResult = MutableLiveData<Result<SaleCompletionResult>?>()
    val saleResult: LiveData<Result<SaleCompletionResult>?> = _saleResult

    fun completeSale(cartItems: List<CartItem>, paymentMethod: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                billingRepository.completeSale(cartItems, paymentMethod)
            }.onSuccess {
                _saleResult.postValue(Result.success(it))
            }.onFailure {
                _saleResult.postValue(Result.failure(it))
            }
        }
    }

    fun clearSaleResult() {
        _saleResult.value = null
    }
}
