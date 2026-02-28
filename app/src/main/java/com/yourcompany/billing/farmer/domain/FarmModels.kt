package com.yourcompany.billing.farmer.domain

import com.yourcompany.billing.farmer.data.local.entity.CropEntity
import com.yourcompany.billing.farmer.data.local.entity.IncomeEntity
import com.yourcompany.billing.farmer.data.local.entity.InvestmentEntity
import com.yourcompany.billing.farmer.data.local.entity.LoanEntity
import com.yourcompany.billing.farmer.data.local.entity.LoanPaymentEntity
import com.yourcompany.billing.farmer.data.local.entity.MasterCategoryEntity

data class LoanSnapshot(
    val loan: LoanEntity,
    val outstandingPrincipal: Double,
    val outstandingInterest: Double,
    val totalDue: Double,
    val isClosed: Boolean
)

data class CropFinancialSummary(
    val crop: CropEntity,
    val totalInvestment: Double,
    val totalLoanTaken: Double,
    val outstandingDebt: Double,
    val outstandingInterest: Double,
    val totalIncome: Double,
    val netResult: Double,
    val revenueAboveInvestment: Boolean
)

data class OverviewData(
    val totalInvestment: Double,
    val totalDebt: Double,
    val totalInterest: Double,
    val totalIncome: Double,
    val netResult: Double,
    val crops: List<CropFinancialSummary>
)

data class CropDetailState(
    val summary: CropFinancialSummary?,
    val investments: List<InvestmentEntity>,
    val loanSnapshots: List<LoanSnapshot>,
    val loanPayments: List<LoanPaymentEntity>,
    val income: List<IncomeEntity>,
    val categories: List<MasterCategoryEntity>
)

