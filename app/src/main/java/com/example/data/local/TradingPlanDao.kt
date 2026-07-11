package com.example.data.local

import androidx.room.*
import com.example.data.model.TradingPlan
import kotlinx.coroutines.flow.Flow

@Dao
interface TradingPlanDao {
    @Query("SELECT * FROM trading_plans WHERE id = 1")
    fun getTradingPlan(): Flow<TradingPlan?>

    @Query("SELECT * FROM trading_plans WHERE id = 1")
    suspend fun getTradingPlanDirect(): TradingPlan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTradingPlan(plan: TradingPlan)
}
