package com.yourcompany.billing.presentation.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.yourcompany.billing.BillingApp

class BillingViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val container = (application as BillingApp).container
        return when {
            modelClass.isAssignableFrom(ProductViewModel::class.java) -> {
                ProductViewModel(container.productRepository) as T
            }

            modelClass.isAssignableFrom(CartViewModel::class.java) -> {
                CartViewModel() as T
            }

            modelClass.isAssignableFrom(BillingViewModel::class.java) -> {
                BillingViewModel(container.billingRepository) as T
            }

            modelClass.isAssignableFrom(SalesViewModel::class.java) -> {
                SalesViewModel(container.salesRepository) as T
            }

            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(application.applicationContext) as T
            }

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
