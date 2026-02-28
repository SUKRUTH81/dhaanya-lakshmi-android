package com.yourcompany.billing.farmer.domain

import com.yourcompany.billing.farmer.data.local.entity.LoanEntity
import com.yourcompany.billing.farmer.data.local.entity.LoanPaymentEntity
import com.yourcompany.billing.farmer.util.DateUtils
import kotlin.math.max

object LoanCalculator {
    fun compute(
        loan: LoanEntity,
        payments: List<LoanPaymentEntity>,
        asOfDay: Long
    ): LoanSnapshot {
        val rate = loan.interestRate / 100.0
        var outstandingPrincipal = loan.principal
        var outstandingInterest = 0.0
        var cursorDate = loan.dateTaken

        val orderedPayments = payments.sortedWith(compareBy<LoanPaymentEntity> { it.paymentDate }.thenBy { it.id })

        orderedPayments.forEach { payment ->
            if (outstandingPrincipal <= 0.0 && outstandingInterest <= 0.0) return@forEach

            val paymentDate = max(payment.paymentDate, cursorDate)
            val days = DateUtils.daysBetween(cursorDate, paymentDate)
            if (days > 0) {
                outstandingInterest += outstandingPrincipal * rate * (days.toDouble() / 365.0)
            }

            var remainingPayment = payment.amount
            if (remainingPayment <= outstandingInterest) {
                outstandingInterest -= remainingPayment
            } else {
                remainingPayment -= outstandingInterest
                outstandingInterest = 0.0
                outstandingPrincipal = (outstandingPrincipal - remainingPayment).coerceAtLeast(0.0)
            }
            cursorDate = paymentDate
        }

        val today = max(asOfDay, cursorDate)
        val pendingDays = DateUtils.daysBetween(cursorDate, today)
        if (pendingDays > 0 && outstandingPrincipal > 0.0) {
            outstandingInterest += outstandingPrincipal * rate * (pendingDays.toDouble() / 365.0)
        }

        val cleanPrincipal = if (outstandingPrincipal < 0.01) 0.0 else outstandingPrincipal
        val cleanInterest = if (outstandingInterest < 0.01) 0.0 else outstandingInterest

        return LoanSnapshot(
            loan = loan,
            outstandingPrincipal = cleanPrincipal,
            outstandingInterest = cleanInterest,
            totalDue = cleanPrincipal + cleanInterest,
            isClosed = cleanPrincipal <= 0.0
        )
    }
}

