package com.yourcompany.billing

import android.app.Application
import com.yourcompany.billing.data.local.BillingDatabase
import com.yourcompany.billing.data.repository.BillingRepository
import com.yourcompany.billing.data.repository.ProductRepository
import com.yourcompany.billing.data.repository.SalesRepository
import com.yourcompany.billing.farmer.data.local.FarmerDatabase
import com.yourcompany.billing.farmer.data.remote.ApiClient
import com.yourcompany.billing.farmer.data.repository.FarmerRepository
import com.yourcompany.billing.farmer.util.AppPreferences
import com.yourcompany.billing.farmer.util.LocaleManager
import com.yourcompany.billing.farmer.worker.SyncWorker
import com.yourcompany.billing.worker.BackupWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BillingApp : Application() {
    lateinit var container: AppContainer
        private set
    lateinit var farmerContainer: FarmerAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        LocaleManager.applyStoredLocale(this)
        container = AppContainer(this)
        farmerContainer = FarmerAppContainer(this)
        BackupWorker.schedulePeriodic(this)
        SyncWorker.schedulePeriodic(this)
    }
}

class AppContainer(application: Application) {
    private val database = BillingDatabase.getInstance(application)

    val productRepository = ProductRepository(database.productDao())
    val billingRepository = BillingRepository(database)
    val salesRepository = SalesRepository(database.saleDao(), database.saleItemDao())
    val billingDatabase = database
}

class FarmerAppContainer(application: Application) {
    private val database = FarmerDatabase.getInstance(application)
    val appPreferences = AppPreferences(application)
    private val apiClient = ApiClient(appPreferences)

    val repository = FarmerRepository(
        dao = database.farmerDao(),
        preferences = appPreferences,
        apiClient = apiClient,
        context = application
    )

    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        initScope.launch {
            repository.initialize()
        }
    }
}

