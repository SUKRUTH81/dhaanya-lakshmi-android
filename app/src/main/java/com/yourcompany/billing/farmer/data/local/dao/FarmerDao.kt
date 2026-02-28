package com.yourcompany.billing.farmer.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.yourcompany.billing.farmer.data.local.entity.CropEntity
import com.yourcompany.billing.farmer.data.local.entity.FarmerEntity
import com.yourcompany.billing.farmer.data.local.entity.IncomeEntity
import com.yourcompany.billing.farmer.data.local.entity.InvestmentEntity
import com.yourcompany.billing.farmer.data.local.entity.LoanEntity
import com.yourcompany.billing.farmer.data.local.entity.LoanPaymentEntity
import com.yourcompany.billing.farmer.data.local.entity.MasterCategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmerDao {
    @Query("SELECT * FROM farmers WHERE android_id = :androidId LIMIT 1")
    suspend fun getFarmerByAndroidId(androidId: String): FarmerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFarmer(farmer: FarmerEntity): Long

    @Update
    suspend fun updateFarmer(farmer: FarmerEntity)

    @Query("SELECT * FROM crops ORDER BY crop_name COLLATE NOCASE ASC")
    fun observeCrops(): Flow<List<CropEntity>>

    @Query("SELECT * FROM crops WHERE id = :cropId LIMIT 1")
    fun observeCrop(cropId: Long): Flow<CropEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrop(crop: CropEntity): Long

    @Update
    suspend fun updateCrop(crop: CropEntity)

    @Query("SELECT * FROM investments ORDER BY date DESC, id DESC")
    fun observeAllInvestments(): Flow<List<InvestmentEntity>>

    @Query("SELECT * FROM investments WHERE crop_id = :cropId ORDER BY date DESC, id DESC")
    fun observeInvestments(cropId: Long): Flow<List<InvestmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvestment(investment: InvestmentEntity): Long

    @Query("SELECT * FROM loans ORDER BY date_taken DESC, id DESC")
    fun observeAllLoans(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE crop_id = :cropId ORDER BY date_taken DESC, id DESC")
    fun observeLoans(cropId: Long): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE crop_id = :cropId AND is_closed = 0 ORDER BY date_taken DESC")
    suspend fun getOpenLoans(cropId: Long): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE id = :loanId LIMIT 1")
    suspend fun getLoanById(loanId: Long): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: LoanEntity): Long

    @Update
    suspend fun updateLoan(loan: LoanEntity)

    @Query("SELECT * FROM loan_payments ORDER BY payment_date DESC, id DESC")
    fun observeAllLoanPayments(): Flow<List<LoanPaymentEntity>>

    @Query("SELECT * FROM loan_payments WHERE loan_id = :loanId ORDER BY payment_date ASC, id ASC")
    suspend fun getPaymentsForLoan(loanId: Long): List<LoanPaymentEntity>

    @Query(
        "SELECT lp.* FROM loan_payments lp INNER JOIN loans l ON l.id = lp.loan_id WHERE l.crop_id = :cropId ORDER BY lp.payment_date DESC, lp.id DESC"
    )
    fun observeLoanPaymentsForCrop(cropId: Long): Flow<List<LoanPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanPayment(payment: LoanPaymentEntity): Long

    @Query("SELECT * FROM income ORDER BY date DESC, id DESC")
    fun observeAllIncome(): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM income WHERE crop_id = :cropId ORDER BY date DESC, id DESC")
    fun observeIncome(cropId: Long): Flow<List<IncomeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncome(income: IncomeEntity): Long

    @Query("SELECT * FROM masters ORDER BY is_default DESC, category_name COLLATE NOCASE ASC")
    fun observeMasterCategories(): Flow<List<MasterCategoryEntity>>

    @Query("SELECT * FROM masters ORDER BY is_default DESC, category_name COLLATE NOCASE ASC")
    suspend fun getMasterCategories(): List<MasterCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMasterCategory(category: MasterCategoryEntity): Long

    @Query("SELECT * FROM crops WHERE is_synced = 0")
    suspend fun getUnsyncedCrops(): List<CropEntity>

    @Query("SELECT * FROM investments WHERE is_synced = 0")
    suspend fun getUnsyncedInvestments(): List<InvestmentEntity>

    @Query("SELECT * FROM loans WHERE is_synced = 0")
    suspend fun getUnsyncedLoans(): List<LoanEntity>

    @Query("SELECT * FROM loan_payments WHERE is_synced = 0")
    suspend fun getUnsyncedLoanPayments(): List<LoanPaymentEntity>

    @Query("SELECT * FROM income WHERE is_synced = 0")
    suspend fun getUnsyncedIncome(): List<IncomeEntity>

    @Query("UPDATE crops SET is_synced = 1, last_synced_at = :syncedAt WHERE id IN (:ids)")
    suspend fun markCropsSynced(ids: List<Long>, syncedAt: Long)

    @Query("UPDATE investments SET is_synced = 1, last_synced_at = :syncedAt WHERE id IN (:ids)")
    suspend fun markInvestmentsSynced(ids: List<Long>, syncedAt: Long)

    @Query("UPDATE loans SET is_synced = 1, last_synced_at = :syncedAt WHERE id IN (:ids)")
    suspend fun markLoansSynced(ids: List<Long>, syncedAt: Long)

    @Query("UPDATE loan_payments SET is_synced = 1, last_synced_at = :syncedAt WHERE id IN (:ids)")
    suspend fun markLoanPaymentsSynced(ids: List<Long>, syncedAt: Long)

    @Query("UPDATE income SET is_synced = 1, last_synced_at = :syncedAt WHERE id IN (:ids)")
    suspend fun markIncomeSynced(ids: List<Long>, syncedAt: Long)
}

