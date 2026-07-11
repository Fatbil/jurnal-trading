package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trading_plans")
data class TradingPlan(
    @PrimaryKey val id: Int = 1, // Single active trading plan for simplicity
    val initialCapital: Double = 10000.0,
    val currentBalance: Double = 10000.0,
    val riskPerTradePercent: Double = 1.0,
    val dailyTargetPercent: Double = 1.0,
    val weeklyTargetPercent: Double = 5.0,
    val monthlyTargetPercent: Double = 20.0,
    val maxDrawdownPercent: Double = 10.0,
    val rules: String = "1. Always use a Stop Loss\n2. Never risk more than 2% per trade\n3. Do not trade news high-impact times\n4. Cut losses quickly\n5. Stick to your proven setups",
    val tradingHours: String = "14:00 - 22:00 UTC",
    val favoritePairs: String = "EURUSD, BTCUSD, XAUUSD",
    val targetDailyDrawdownPercent: Double = 5.0
)
