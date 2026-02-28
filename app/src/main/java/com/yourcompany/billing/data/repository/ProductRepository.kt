package com.yourcompany.billing.data.repository

import androidx.lifecycle.LiveData
import com.yourcompany.billing.data.local.dao.ProductDao
import com.yourcompany.billing.data.local.entity.Product

class ProductRepository(private val productDao: ProductDao) {
    fun getAllProducts(): LiveData<List<Product>> = productDao.getAllProducts()

    suspend fun insertProduct(product: Product) {
        productDao.insert(product)
    }

    suspend fun updateProduct(product: Product) {
        productDao.update(product)
    }

    suspend fun deleteProduct(product: Product) {
        productDao.delete(product)
    }

    suspend fun searchProducts(query: String): List<Product> {
        return productDao.search(query)
    }

    suspend fun getProductByBarcode(barcode: String): Product? {
        return productDao.getByBarcode(barcode)
    }
}
