package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.PsychologyLog
import com.example.data.model.Trade
import com.example.data.model.TradingPlan
import com.example.data.repository.TradingJournalRepository
import com.example.data.api.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class TradingJournalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TradingJournalRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = TradingJournalRepository(
            db.tradeDao(),
            db.psychologyLogDao(),
            db.tradingPlanDao()
        )
        
        // Initialize trading plan with default values if not already present
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getTradingPlanDirect()
            if (existing == null) {
                repository.saveTradingPlan(TradingPlan())
            }
        }
    }

    // --- State Flows from Database ---
    val allTrades: StateFlow<List<Trade>> = repository.allTrades
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPsychologyLogs: StateFlow<List<PsychologyLog>> = repository.allPsychologyLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tradingPlan: StateFlow<TradingPlan> = repository.tradingPlan
        .map { it ?: TradingPlan() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TradingPlan())

    // --- AI Coach Feedback State ---
    private val _aiCoachFeedback = MutableStateFlow<String?>(null)
    val aiCoachFeedback: StateFlow<String?> = _aiCoachFeedback.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    // --- Calculator State ---
    private val _calculatorResult = MutableStateFlow<CalculatorResult?>(null)
    val calculatorResult: StateFlow<CalculatorResult?> = _calculatorResult.asStateFlow()

    // --- CRUD Operations ---
    fun addTrade(trade: Trade) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertTrade(trade)
        }
    }

    fun updateTrade(trade: Trade) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateTrade(trade)
        }
    }

    fun deleteTrade(trade: Trade) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTrade(trade)
        }
    }

    fun addPsychologyLog(mood: Int, stress: Int, confidence: Int, fear: Int, greed: Int, discipline: Int, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val log = PsychologyLog(
                mood = mood,
                stress = stress,
                confidence = confidence,
                fear = fear,
                greed = greed,
                discipline = discipline,
                note = note
            )
            repository.insertPsychologyLog(log)
        }
    }

    fun saveTradingPlan(plan: TradingPlan) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveTradingPlan(plan)
        }
    }

    fun clearAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAllTrades()
            repository.deleteAllPsychologyLogs()
            repository.saveTradingPlan(TradingPlan())
            _aiCoachFeedback.value = null
        }
    }

    // --- Position Size / Risk Calculator ---
    fun calculatePosition(
        accountBalance: Double,
        riskPercent: Double,
        stopLossPips: Double,
        pipValue: Double,
        pair: String
    ) {
        viewModelScope.launch {
            val riskAmount = accountBalance * (riskPercent / 100.0)
            val lotSize = if (stopLossPips > 0 && pipValue > 0) {
                // For Forex, standard lot size: riskAmount / (stopLossPips * pipValue * 10)
                // A simplified standard formula: lotSize = riskAmount / (stopLossPips * pipValue)
                riskAmount / (stopLossPips * pipValue)
            } else {
                0.0
            }
            _calculatorResult.value = CalculatorResult(
                riskAmount = riskAmount,
                positionSizeLots = lotSize,
                stopLossPips = stopLossPips,
                rewardAmount = riskAmount * 2.0 // Example standard 1:2
            )
        }
    }

    // --- Live Calculated Statistics ---
    val stats: StateFlow<TradingStats> = combine(allTrades, tradingPlan) { trades, plan ->
        val totalTrade = trades.size
        val startingCapital = plan.initialCapital
        val netProfit = trades.sumOf { it.profitLoss }
        val totalBalance = startingCapital + netProfit

        val wins = trades.filter { it.status.lowercase() == "win" }
        val losses = trades.filter { it.status.lowercase() == "loss" }
        val breakEvens = trades.filter { it.status.lowercase() == "break even" || it.status.lowercase() == "breakeven" }

        val totalProfit = wins.sumOf { it.profitLoss }
        val totalLoss = kotlin.math.abs(losses.sumOf { it.profitLoss })

        val winRate = if (totalTrade > 0) (wins.size.toDouble() / totalTrade) * 100.0 else 0.0
        val profitFactor = if (totalLoss > 0.0) totalProfit / totalLoss else if (totalProfit > 0.0) 99.9 else 0.0

        val avgWin = if (wins.isNotEmpty()) totalProfit / wins.size else 0.0
        val avgLoss = if (losses.isNotEmpty()) totalLoss / losses.size else 0.0
        
        val largestWin = if (wins.isNotEmpty()) wins.maxOf { it.profitLoss } else 0.0
        val largestLoss = if (losses.isNotEmpty()) losses.minOf { it.profitLoss } else 0.0

        // Drawdown estimation
        var peak = startingCapital
        var maxDrawdown = 0.0
        var currentSum = startingCapital
        
        // Reverse trades to chronological order for equity curve & drawdown
        val chronoTrades = trades.sortedBy { it.timestamp }
        val equityPoints = mutableListOf<Double>().apply { add(startingCapital) }

        for (t in chronoTrades) {
            currentSum += t.profitLoss
            equityPoints.add(currentSum)
            if (currentSum > peak) {
                peak = currentSum
            }
            val dd = (peak - currentSum) / peak * 100.0
            if (dd > maxDrawdown) {
                maxDrawdown = dd
            }
        }

        // Time-based segmentation
        val calendar = Calendar.getInstance()
        val now = System.currentTimeMillis()
        
        calendar.timeInMillis = now
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentDay = calendar.get(Calendar.DAY_OF_YEAR)
        val currentWeek = calendar.get(Calendar.WEEK_OF_YEAR)

        var tradesToday = 0
        var tradesThisWeek = 0
        var tradesThisMonth = 0

        for (t in trades) {
            calendar.timeInMillis = t.timestamp
            val tYear = calendar.get(Calendar.YEAR)
            if (tYear == currentYear) {
                val tMonth = calendar.get(Calendar.MONTH)
                val tDay = calendar.get(Calendar.DAY_OF_YEAR)
                val tWeek = calendar.get(Calendar.WEEK_OF_YEAR)

                if (tMonth == currentMonth) {
                    tradesThisMonth++
                }
                if (tWeek == currentWeek) {
                    tradesThisWeek++
                }
                if (tDay == currentDay) {
                    tradesToday++
                }
            }
        }

        TradingStats(
            totalBalance = totalBalance,
            totalProfit = totalProfit,
            totalLoss = totalLoss,
            netProfit = netProfit,
            winRate = winRate,
            profitFactor = profitFactor,
            averageWin = avgWin,
            averageLoss = avgLoss,
            largestWin = largestWin,
            largestLoss = largestLoss,
            totalTrade = totalTrade,
            tradeToday = tradesToday,
            tradeThisWeek = tradesThisWeek,
            tradeThisMonth = tradesThisMonth,
            maxDrawdown = maxDrawdown,
            equityCurve = equityPoints
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TradingStats()
    )

    // --- AI Trading Coach Trigger ---
    fun askAICoach() {
        if (_isAnalyzing.value) return
        _isAnalyzing.value = true

        viewModelScope.launch {
            val tradesList = allTrades.value.take(20) // Analyze last 20 trades for tokens economy
            val psychoList = allPsychologyLogs.value.take(7) // Analyze last 7 psychology logs
            val planValue = tradingPlan.value

            val prompt = buildString {
                append("Bertindaklah sebagai AI Trading Coach profesional, Financial Software Engineer, dan Trading Performance Coach.\n\n")
                append("Berikut adalah data jurnal trading user kami:\n")
                append("- Modal Awal: $${planValue.initialCapital}\n")
                append("- Aturan Trading: \n${planValue.rules}\n")
                append("- Target Bulanan: ${planValue.monthlyTargetPercent}%\n")
                append("- Pasangan Aset Favorit: ${planValue.favoritePairs}\n\n")

                append("Log 20 Trade Terakhir:\n")
                if (tradesList.isEmpty()) {
                    append("- Belum ada transaksi yang tercatat.\n")
                } else {
                    tradesList.forEachIndexed { idx, t ->
                        append("${idx + 1}. Pair: ${t.pair} | Market: ${t.market} | Direction: ${t.direction} | Setup: ${t.setup} | Profit/Loss: $${t.profitLoss} | Status: ${t.status} | SL: ${t.stopLoss} | TP: ${t.takeProfit} | Notes: ${t.notes} | Psiko Entry/Exit: ${t.psychologyEntry} / ${t.psychologyExit}\n")
                    }
                }

                append("\nLog Psikologi Terakhir (Skala 1-10):\n")
                if (psychoList.isEmpty()) {
                    append("- Belum ada log psikologi yang tercatat.\n")
                } else {
                    psychoList.forEachIndexed { idx, p ->
                        append("${idx + 1}. Mood: ${p.mood} | Stress: ${p.stress} | Confidence: ${p.confidence} | Fear: ${p.fear} | Greed: ${p.greed} | Discipline: ${p.discipline} | Catatan: ${p.note}\n")
                    }
                }

                append("\nTugas Anda:\n")
                append("1. Berikan **Skor Kualitas Trading** (0-100) dan alasan di baliknya.\n")
                append("2. Deteksi apakah ada tanda-tanda **Revenge Trading**, **Overtrading**, atau **FOMO**.\n")
                append("3. Analisis setup terbaik dan terburuk berdasarkan log.\n")
                append("4. Identifikasi pelanggaran aturan trading yang mungkin terjadi (misal: risk terlalu besar, notes kosong, emosi buruk).\n")
                append("5. Berikan rekomendasi peningkatan konkret dan actionable dalam format markdown Bahasa Indonesia yang ramah, profesional, dan memotivasi.")
            }

            val feedback = withContext(Dispatchers.IO) {
                GeminiClient.getCoachFeedback(prompt)
            }
            _aiCoachFeedback.value = feedback
            _isAnalyzing.value = false
        }
    }

}

// --- Data Holders ---
data class TradingStats(
    val totalBalance: Double = 10000.0,
    val totalProfit: Double = 0.0,
    val totalLoss: Double = 0.0,
    val netProfit: Double = 0.0,
    val winRate: Double = 0.0,
    val profitFactor: Double = 0.0,
    val averageWin: Double = 0.0,
    val averageLoss: Double = 0.0,
    val largestWin: Double = 0.0,
    val largestLoss: Double = 0.0,
    val totalTrade: Int = 0,
    val tradeToday: Int = 0,
    val tradeThisWeek: Int = 0,
    val tradeThisMonth: Int = 0,
    val maxDrawdown: Double = 0.0,
    val equityCurve: List<Double> = listOf(10000.0)
)

data class CalculatorResult(
    val riskAmount: Double,
    val positionSizeLots: Double,
    val stopLossPips: Double,
    val rewardAmount: Double
)
