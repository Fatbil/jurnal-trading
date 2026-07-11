package com.example.data.repository

import com.example.data.local.TradeDao
import com.example.data.local.PsychologyLogDao
import com.example.data.local.TradingPlanDao
import com.example.data.model.Trade
import com.example.data.model.PsychologyLog
import com.example.data.model.TradingPlan
import kotlinx.coroutines.flow.Flow

class TradingJournalRepository(
    private val tradeDao: TradeDao,
    private val psychologyLogDao: PsychologyLogDao,
    private val tradingPlanDao: TradingPlanDao
) {
    val allTrades: Flow<List<Trade>> = tradeDao.getAllTrades()
    val allPsychologyLogs: Flow<List<PsychologyLog>> = psychologyLogDao.getAllLogs()
    val tradingPlan: Flow<TradingPlan?> = tradingPlanDao.getTradingPlan()

    suspend fun getTradeById(id: Int): Trade? {
        return tradeDao.getTradeById(id)
    }

    suspend fun insertTrade(trade: Trade): Long {
        return tradeDao.insertTrade(trade)
    }

    suspend fun updateTrade(trade: Trade) {
        tradeDao.updateTrade(trade)
    }

    suspend fun deleteTrade(trade: Trade) {
        tradeDao.deleteTrade(trade)
    }

    suspend fun deleteAllTrades() {
        tradeDao.deleteAllTrades()
    }

    suspend fun insertPsychologyLog(log: PsychologyLog): Long {
        return psychologyLogDao.insertLog(log)
    }

    suspend fun deletePsychologyLog(log: PsychologyLog) {
        psychologyLogDao.deleteLog(log)
    }

    suspend fun deleteAllPsychologyLogs() {
        psychologyLogDao.deleteAllLogs()
    }

    suspend fun getTradingPlanDirect(): TradingPlan? {
        return tradingPlanDao.getTradingPlanDirect()
    }

    suspend fun saveTradingPlan(plan: TradingPlan) {
        tradingPlanDao.insertTradingPlan(plan)
    }
}
