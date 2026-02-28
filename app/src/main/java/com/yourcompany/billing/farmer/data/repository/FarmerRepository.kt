package com.yourcompany.billing.farmer.data.repository

import android.content.Context
import com.yourcompany.billing.farmer.data.local.dao.FarmerDao
import com.yourcompany.billing.farmer.data.local.entity.CropEntity
import com.yourcompany.billing.farmer.data.local.entity.FarmerEntity
import com.yourcompany.billing.farmer.data.local.entity.IncomeEntity
import com.yourcompany.billing.farmer.data.local.entity.InvestmentEntity
import com.yourcompany.billing.farmer.data.local.entity.LoanEntity
import com.yourcompany.billing.farmer.data.local.entity.LoanPaymentEntity
import com.yourcompany.billing.farmer.data.local.entity.MasterCategoryEntity
import com.yourcompany.billing.farmer.data.remote.ApiClient
import com.yourcompany.billing.farmer.domain.CropDetailState
import com.yourcompany.billing.farmer.domain.CropFinancialSummary
import com.yourcompany.billing.farmer.domain.LoanCalculator
import com.yourcompany.billing.farmer.domain.OverviewData
import com.yourcompany.billing.farmer.util.AndroidIdProvider
import com.yourcompany.billing.farmer.util.AppPreferences
import com.yourcompany.billing.farmer.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class FarmerRepository(
    private val dao: FarmerDao,
    private val preferences: AppPreferences,
    private val apiClient: ApiClient,
    private val context: Context
) {
    private val defaultCategories = listOf(
        "Seeds",
        "Pesticides",
        "Baby Plants",
        "Fertilizers",
        "Labour",
        "Machinery",
        "Others"
    )

    suspend fun initialize() {
        ensureFarmer()
        ensureDefaultCategories()
    }

    fun observeOverview(): Flow<OverviewData> {
        return combine(
            dao.observeCrops(),
            dao.observeAllInvestments(),
            dao.observeAllLoans(),
            dao.observeAllLoanPayments(),
            dao.observeAllIncome()
        ) { crops, investments, loans, payments, income ->
            val paymentsByLoan = payments.groupBy { it.loanId }
            val summaries = crops.map { crop ->
                toCropSummary(crop, investments, loans, paymentsByLoan, income)
            }.sortedBy { it.crop.cropName.lowercase(Locale.getDefault()) }

            OverviewData(
                totalInvestment = summaries.sumOf { it.totalInvestment },
                totalDebt = summaries.sumOf { it.outstandingDebt },
                totalInterest = summaries.sumOf { it.outstandingInterest },
                totalIncome = summaries.sumOf { it.totalIncome },
                netResult = summaries.sumOf { it.netResult },
                crops = summaries
            )
        }
    }

    fun observeCropDetail(cropId: Long): Flow<CropDetailState> {
        return combine(
            combine(
                dao.observeCrop(cropId),
                dao.observeInvestments(cropId),
                dao.observeLoans(cropId),
                dao.observeLoanPaymentsForCrop(cropId),
                dao.observeIncome(cropId)
            ) { crop, investments, loans, loanPayments, income ->
                CropDetailInputs(crop, investments, loans, loanPayments, income)
            },
            dao.observeMasterCategories()
        ) { inputs, categories ->
            val crop = inputs.crop
            val investments = inputs.investments
            val loans = inputs.loans
            val loanPayments = inputs.loanPayments
            val income = inputs.income

            if (crop == null) {
                CropDetailState(
                    summary = null,
                    investments = emptyList(),
                    loanSnapshots = emptyList(),
                    loanPayments = emptyList(),
                    income = emptyList(),
                    categories = categories
                )
            } else {
                val paymentsByLoan = loanPayments.groupBy { it.loanId }
                val loanSnapshots = loans.map {
                    LoanCalculator.compute(it, paymentsByLoan[it.id].orEmpty(), DateUtils.todayEpochDay())
                }

                CropDetailState(
                    summary = toCropSummary(crop, investments, loans, paymentsByLoan, income),
                    investments = investments,
                    loanSnapshots = loanSnapshots,
                    loanPayments = loanPayments,
                    income = income,
                    categories = categories
                )
            }
        }
    }

    private data class CropDetailInputs(
        val crop: CropEntity?,
        val investments: List<InvestmentEntity>,
        val loans: List<LoanEntity>,
        val loanPayments: List<LoanPaymentEntity>,
        val income: List<IncomeEntity>
    )

    suspend fun addCrop(cropName: String, season: String, startDate: Long) {
        val farmer = ensureFarmer()
        dao.insertCrop(
            CropEntity(
                farmerId = farmer.id,
                cropName = cropName.trim(),
                season = season.trim(),
                startDate = startDate,
                isSynced = false
            )
        )
    }

    suspend fun addInvestment(cropId: Long, category: String, amount: Double, date: Long, note: String) {
        dao.insertInvestment(
            InvestmentEntity(
                cropId = cropId,
                category = category.trim(),
                amount = amount,
                date = date,
                note = note.trim(),
                isSynced = false
            )
        )
    }

    suspend fun addCustomCategory(category: String) {
        val normalized = category.trim()
        if (normalized.isBlank()) return
        dao.insertMasterCategory(MasterCategoryEntity(categoryName = normalized, isDefault = false))
    }

    suspend fun addLoan(cropId: Long, source: String, principal: Double, interestRate: Double, dateTaken: Long) {
        dao.insertLoan(
            LoanEntity(
                cropId = cropId,
                source = source.trim(),
                principal = principal,
                interestRate = interestRate,
                dateTaken = dateTaken,
                remainingPrincipal = principal,
                isClosed = false,
                isSynced = false
            )
        )
    }

    suspend fun addLoanPayment(
        loanId: Long,
        amount: Double,
        paymentDate: Long,
        incomeSource: String,
        note: String
    ) {
        dao.insertLoanPayment(
            LoanPaymentEntity(
                loanId = loanId,
                amount = amount,
                paymentDate = paymentDate,
                incomeSource = incomeSource.trim(),
                note = note.trim(),
                isSynced = false
            )
        )

        val loan = dao.getLoanById(loanId) ?: return
        val payments = dao.getPaymentsForLoan(loanId)
        val snapshot = LoanCalculator.compute(
            loan = loan,
            payments = payments,
            asOfDay = maxOf(DateUtils.todayEpochDay(), paymentDate)
        )

        dao.updateLoan(
            loan.copy(
                remainingPrincipal = snapshot.outstandingPrincipal,
                isClosed = snapshot.isClosed,
                isSynced = false,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun addIncome(cropId: Long, amount: Double, date: Long, source: String, note: String) {
        dao.insertIncome(
            IncomeEntity(
                cropId = cropId,
                amount = amount,
                date = date,
                source = source.trim(),
                note = note.trim(),
                isSynced = false
            )
        )
    }

    suspend fun getOpenLoans(cropId: Long): List<LoanEntity> = dao.getOpenLoans(cropId)

    fun getLanguageCode(): String = preferences.languageCode

    fun setLanguageCode(languageCode: String) {
        preferences.languageCode = languageCode
    }

    fun getServerUrl(): String = preferences.serverBaseUrl

    fun setServerUrl(url: String) {
        preferences.serverBaseUrl = url
    }

    fun hasValidLicenseLocally(): Boolean = preferences.hasActiveLicense()

    fun getLastSyncEpochMillis(): Long = preferences.lastSyncEpochMillis

    fun getFarmerName(): String = preferences.farmerName

    fun getFarmerPhone(): String = preferences.farmerPhone

    suspend fun saveFarmerProfile(name: String, phone: String) {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        preferences.farmerName = trimmedName
        preferences.farmerPhone = trimmedPhone

        val existing = ensureFarmer()
        dao.updateFarmer(
            existing.copy(
                name = if (trimmedName.isBlank()) existing.name else trimmedName,
                phone = if (trimmedPhone.isBlank()) existing.phone else trimmedPhone,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    fun getAndroidId(): String = AndroidIdProvider.getAndroidId(context)

    suspend fun activateLicense(licenseKey: String): Result<Boolean> {
        val androidId = getAndroidId()
        val result = apiClient.activateLicense(androidId, licenseKey.trim())
        return result.map { response ->
            if (response.token.isBlank()) return@map false
            preferences.licenseToken = response.token
            preferences.licenseExpiryEpochSeconds = response.expiresAtEpochSeconds
            true
        }
    }

    suspend fun validateStoredLicense(): Boolean {
        if (!preferences.hasActiveLicense()) return false
        val token = preferences.licenseToken
        if (token.isBlank()) return false

        val remoteResult = apiClient.validateLicense(getAndroidId(), token)
        return if (remoteResult.isSuccess) {
            val valid = remoteResult.getOrDefault(false)
            if (!valid) preferences.clearLicense()
            valid
        } else {
            // Offline fallback: keep local validity if token is not expired.
            preferences.hasActiveLicense()
        }
    }

    suspend fun syncNow(): Result<Unit> {
        val token = preferences.licenseToken
        if (token.isBlank()) return Result.failure(IllegalStateException("License token not available"))

        val unsyncedCrops = dao.getUnsyncedCrops()
        val unsyncedInvestments = dao.getUnsyncedInvestments()
        val unsyncedLoans = dao.getUnsyncedLoans()
        val unsyncedLoanPayments = dao.getUnsyncedLoanPayments()
        val unsyncedIncome = dao.getUnsyncedIncome()

        if (
            unsyncedCrops.isEmpty() &&
            unsyncedInvestments.isEmpty() &&
            unsyncedLoans.isEmpty() &&
            unsyncedLoanPayments.isEmpty() &&
            unsyncedIncome.isEmpty()
        ) {
            preferences.lastSyncEpochMillis = System.currentTimeMillis()
            return Result.success(Unit)
        }

        val payload = JSONObject().apply {
            put("android_id", getAndroidId())
            put("farmer_name", preferences.farmerName)
            put("farmer_phone", preferences.farmerPhone)
            put("crops", JSONArray(unsyncedCrops.map { cropToJson(it) }))
            put("investments", JSONArray(unsyncedInvestments.map { investmentToJson(it) }))
            put("loans", JSONArray(unsyncedLoans.map { loanToJson(it) }))
            put("loan_payments", JSONArray(unsyncedLoanPayments.map { loanPaymentToJson(it) }))
            put("income", JSONArray(unsyncedIncome.map { incomeToJson(it) }))
        }

        return apiClient.pushSync(token, payload).mapCatching { syncResult ->
            val syncedAt = syncResult.syncedAtEpochMillis

            if (unsyncedCrops.isNotEmpty()) {
                dao.markCropsSynced(unsyncedCrops.map { it.id }, syncedAt)
            }
            if (unsyncedInvestments.isNotEmpty()) {
                dao.markInvestmentsSynced(unsyncedInvestments.map { it.id }, syncedAt)
            }
            if (unsyncedLoans.isNotEmpty()) {
                dao.markLoansSynced(unsyncedLoans.map { it.id }, syncedAt)
            }
            if (unsyncedLoanPayments.isNotEmpty()) {
                dao.markLoanPaymentsSynced(unsyncedLoanPayments.map { it.id }, syncedAt)
            }
            if (unsyncedIncome.isNotEmpty()) {
                dao.markIncomeSynced(unsyncedIncome.map { it.id }, syncedAt)
            }

            preferences.lastSyncEpochMillis = syncedAt
        }
    }

    private suspend fun ensureFarmer(): FarmerEntity {
        val androidId = getAndroidId()
        val existing = dao.getFarmerByAndroidId(androidId)
        if (existing != null) return existing

        val name = preferences.farmerName.ifBlank { "Farmer" }
        val phone = preferences.farmerPhone
        val farmerId = dao.insertFarmer(
            FarmerEntity(
                name = name,
                phone = phone,
                androidId = androidId
            )
        )
        return FarmerEntity(
            id = farmerId,
            name = name,
            phone = phone,
            androidId = androidId
        )
    }

    private suspend fun ensureDefaultCategories() {
        val existing = dao.getMasterCategories().map { it.categoryName.lowercase(Locale.getDefault()) }.toSet()
        defaultCategories.forEach { category ->
            if (!existing.contains(category.lowercase(Locale.getDefault()))) {
                dao.insertMasterCategory(MasterCategoryEntity(categoryName = category, isDefault = true))
            }
        }
    }

    private fun toCropSummary(
        crop: CropEntity,
        investments: List<InvestmentEntity>,
        loans: List<LoanEntity>,
        paymentsByLoan: Map<Long, List<LoanPaymentEntity>>,
        income: List<IncomeEntity>
    ): CropFinancialSummary {
        val cropInvestments = investments.filter { it.cropId == crop.id }
        val cropLoans = loans.filter { it.cropId == crop.id }
        val cropIncome = income.filter { it.cropId == crop.id }

        val loanSnapshots = cropLoans.map {
            LoanCalculator.compute(
                it,
                paymentsByLoan[it.id].orEmpty(),
                DateUtils.todayEpochDay()
            )
        }

        val totalInvestment = cropInvestments.sumOf { it.amount }
        val totalIncome = cropIncome.sumOf { it.amount }
        val totalLoanTaken = cropLoans.sumOf { it.principal }
        val debt = loanSnapshots.sumOf { it.outstandingPrincipal }
        val interest = loanSnapshots.sumOf { it.outstandingInterest }

        return CropFinancialSummary(
            crop = crop,
            totalInvestment = totalInvestment,
            totalLoanTaken = totalLoanTaken,
            outstandingDebt = debt,
            outstandingInterest = interest,
            totalIncome = totalIncome,
            netResult = totalIncome - totalInvestment - debt - interest,
            revenueAboveInvestment = totalIncome >= totalInvestment
        )
    }

    private fun cropToJson(crop: CropEntity): JSONObject = JSONObject().apply {
        put("id", crop.id)
        put("farmer_id", crop.farmerId)
        put("crop_name", crop.cropName)
        put("season", crop.season)
        put("start_date", crop.startDate)
        put("updated_at", crop.updatedAt)
    }

    private fun investmentToJson(investment: InvestmentEntity): JSONObject = JSONObject().apply {
        put("id", investment.id)
        put("crop_id", investment.cropId)
        put("category", investment.category)
        put("amount", investment.amount)
        put("date", investment.date)
        put("note", investment.note)
    }

    private fun loanToJson(loan: LoanEntity): JSONObject = JSONObject().apply {
        put("id", loan.id)
        put("crop_id", loan.cropId)
        put("source", loan.source)
        put("principal", loan.principal)
        put("interest_rate", loan.interestRate)
        put("date_taken", loan.dateTaken)
        put("remaining_principal", loan.remainingPrincipal)
        put("is_closed", loan.isClosed)
        put("updated_at", loan.updatedAt)
    }

    private fun loanPaymentToJson(payment: LoanPaymentEntity): JSONObject = JSONObject().apply {
        put("id", payment.id)
        put("loan_id", payment.loanId)
        put("amount", payment.amount)
        put("payment_date", payment.paymentDate)
        put("income_source", payment.incomeSource)
        put("note", payment.note)
    }

    private fun incomeToJson(income: IncomeEntity): JSONObject = JSONObject().apply {
        put("id", income.id)
        put("crop_id", income.cropId)
        put("amount", income.amount)
        put("date", income.date)
        put("source", income.source)
        put("note", income.note)
    }
}

