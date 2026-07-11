package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trades")
data class Trade(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val pair: String,
    val market: String, // Forex, Crypto, Stock, Commodity, Index
    val direction: String, // Long, Short
    val setup: String, // Breakout, Pullback, Scalping, Swing, Position
    val entryPrice: Double,
    val exitPrice: Double,
    val stopLoss: Double,
    val takeProfit: Double,
    val lotSize: Double,
    val riskPercent: Double,
    val commission: Double = 0.0,
    val swap: Double = 0.0,
    val profitLoss: Double, // can be positive or negative
    val rMultiple: Double = 0.0,
    val status: String, // Win, Loss, Break Even
    val screenshotBefore: String = "", // URL or local path
    val screenshotAfter: String = "",  // URL or local path
    val tradingViewLink: String = "",
    val notes: String = "",
    val psychologyEntry: String = "",
    val psychologyExit: String = "",
    val checklistBefore: String = "", // Comma-separated or serialized JSON
    val checklistAfter: String = "",   // Comma-separated or serialized JSON
    val tags: String = "" // Comma-separated tags
)
