package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PsychologyLog
import com.example.data.model.Trade
import com.example.data.model.TradingPlan
import com.example.ui.components.EquityCurveChart
import com.example.ui.components.HorizontalPerformanceBarChart
import com.example.ui.components.WinLossDonutChart
import com.example.ui.viewmodel.TradingJournalViewModel
import com.example.ui.viewmodel.TradingStats
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: TradingJournalViewModel,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val trades by viewModel.allTrades.collectAsStateWithLifecycle()
    val logs by viewModel.allPsychologyLogs.collectAsStateWithLifecycle()
    val plan by viewModel.tradingPlan.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val aiFeedback by viewModel.aiCoachFeedback.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val calcResult by viewModel.calculatorResult.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(TradingTab.DASHBOARD) }
    var showAddTradeDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            "Trading Journal Pro",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        // Quick seed dummy data for demonstration
                        seedDemoData(viewModel)
                    }) {
                        Icon(
                            imageVector = Icons.Filled.CloudDownload,
                            contentDescription = "Seed Demo Data",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = {
                        viewModel.clearAllData()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Reset All Data",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                TradingTab.values().forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (activeTab == tab) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = tab.title
                            )
                        },
                        label = {
                            Text(
                                tab.title,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            if (activeTab == TradingTab.JOURNAL) {
                FloatingActionButton(
                    onClick = { showAddTradeDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_trade_fab")
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = "Add Trade")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "TabTransition"
            ) { targetTab ->
                when (targetTab) {
                    TradingTab.DASHBOARD -> DashboardView(stats = stats, trades = trades)
                    TradingTab.JOURNAL -> JournalView(
                        trades = trades,
                        onDelete = { viewModel.deleteTrade(it) },
                        onEdit = { viewModel.updateTrade(it) }
                    )
                    TradingTab.ANALYTICS -> AnalyticsView(trades = trades)
                    TradingTab.CALENDAR -> TradingCalendarView(trades = trades)
                    TradingTab.COACH -> AICoachView(
                        feedback = aiFeedback,
                        isAnalyzing = isAnalyzing,
                        onAnalyze = { viewModel.askAICoach() }
                    )
                    TradingTab.UTILITIES -> UtilitiesView(
                        viewModel = viewModel,
                        plan = plan,
                        logs = logs,
                        calcResult = calcResult
                    )
                }
            }
        }
    }

    if (showAddTradeDialog) {
        TradeFormDialog(
            onDismiss = { showAddTradeDialog = false },
            onSubmit = { trade ->
                viewModel.addTrade(trade)
                showAddTradeDialog = false
            }
        )
    }
}

// --- Navigation Tabs Enum ---
enum class TradingTab(val title: String, val activeIcon: ImageVector, val inactiveIcon: ImageVector) {
    DASHBOARD("M3 Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    JOURNAL("Journal", Icons.Filled.Book, Icons.Outlined.Book),
    ANALYTICS("Analisis", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    CALENDAR("Kalender", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    COACH("AI Coach", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    UTILITIES("More Tools", Icons.Filled.Category, Icons.Outlined.Category)
}

// ==========================================
// VIEW 1: DASHBOARD VIEW
// ==========================================
@Composable
fun DashboardView(stats: TradingStats, trades: List<Trade>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Ringkasan Kinerja",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Main Financial Metrics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard(
                        title = "Total Balance",
                        value = String.format("$%.2f", stats.totalBalance),
                        icon = Icons.Filled.AccountBalanceWallet,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Win Rate",
                        value = String.format("%.1f%%", stats.winRate),
                        icon = Icons.Filled.Percent,
                        color = Color(0xFF10B981),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard(
                        title = "Net Profit",
                        value = String.format("$%.2f", stats.netProfit),
                        icon = Icons.Filled.TrendingUp,
                        color = if (stats.netProfit >= 0) Color(0xFF10B981) else Color(0xFFEF4444),
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Profit Factor",
                        value = String.format("%.2f", stats.profitFactor),
                        icon = Icons.Filled.QueryStats,
                        color = if (stats.profitFactor >= 1.5) Color(0xFF10B981) else Color(0xFFFBBF24),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Equity Curve Chart Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Kurva Ekuitas (Equity Curve)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    EquityCurveChart(
                        points = stats.equityCurve,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                }
            }
        }

        // More Analytics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1.2f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Win vs Loss", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val winsCount = trades.count { it.status.lowercase() == "win" }
                        val lossesCount = trades.count { it.status.lowercase() == "loss" }
                        val beCount = trades.count { it.status.lowercase() == "break even" || it.status.lowercase() == "breakeven" }
                        
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WinLossDonutChart(wins = winsCount, losses = lossesCount, breakEvens = beCount, modifier = Modifier.size(110.dp))
                        }
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Rincian Statistik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatMiniRow(label = "Rerata Profit", value = String.format("$%.2f", stats.averageWin), isPositive = true)
                        StatMiniRow(label = "Rerata Loss", value = String.format("$%.2f", stats.averageLoss), isPositive = false)
                        StatMiniRow(label = "Profit Terbesar", value = String.format("$%.2f", stats.largestWin), isPositive = true)
                        StatMiniRow(label = "Loss Terbesar", value = String.format("$%.2f", stats.largestLoss), isPositive = false)
                    }
                }
            }
        }

        // Volume & Frequency Cards
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Total Trade", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${stats.totalTrade}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Hari Ini", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${stats.tradeToday}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Minggu Ini", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${stats.tradeThisWeek}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Bulan Ini", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${stats.tradeThisMonth}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(color.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun StatMiniRow(label: String, value: String, isPositive: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isPositive) Color(0xFF10B981) else Color(0xFFEF4444)
        )
    }
}

// ==========================================
// VIEW 2: TRADING JOURNAL VIEW
// ==========================================
@Composable
fun JournalView(
    trades: List<Trade>,
    onDelete: (Trade) -> Unit,
    onEdit: (Trade) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMarket by remember { mutableStateOf("All") }
    var filterStatus by remember { mutableStateOf("All") }
    
    var showImportMock by remember { mutableStateOf(false) }
    var showExportMock by remember { mutableStateOf(false) }

    val filteredTrades = remember(trades, searchQuery, filterMarket, filterStatus) {
        trades.filter {
            val matchesSearch = it.pair.contains(searchQuery, ignoreCase = true) || 
                                it.setup.contains(searchQuery, ignoreCase = true) || 
                                it.notes.contains(searchQuery, ignoreCase = true)
            val matchesMarket = filterMarket == "All" || it.market.lowercase() == filterMarket.lowercase()
            val matchesStatus = filterStatus == "All" || it.status.lowercase() == filterStatus.lowercase()
            matchesSearch && matchesMarket && matchesStatus
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search & Filters Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari Pair, Setup, Catatan...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier
                    .weight(1.5f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
            )

            // Import/Export buttons
            IconButton(onClick = { showImportMock = true }) {
                Icon(imageVector = Icons.Filled.UploadFile, contentDescription = "Import Data", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { showExportMock = true }) {
                Icon(imageVector = Icons.Filled.Download, contentDescription = "Export Data", tint = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Segmented Dropdown Filters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterDropdownButton(
                label = "Market: $filterMarket",
                options = listOf("All", "Forex", "Crypto", "Stock", "Commodity", "Index"),
                onSelected = { filterMarket = it },
                modifier = Modifier.weight(1f)
            )

            FilterDropdownButton(
                label = "Status: $filterStatus",
                options = listOf("All", "Win", "Loss", "Break Even"),
                onSelected = { filterStatus = it },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredTrades.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Book,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Belum ada jurnal trading tercatat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredTrades, key = { it.id }) { trade ->
                    TradeItemCard(
                        trade = trade,
                        onDelete = { onDelete(trade) },
                        onEdit = { onEdit(trade) }
                    )
                }
            }
        }
    }

    if (showImportMock) {
        SimulationImportDialog(onDismiss = { showImportMock = false })
    }

    if (showExportMock) {
        SimulationExportDialog(onDismiss = { showExportMock = false })
    }
}

@Composable
fun FilterDropdownButton(
    label: String,
    options: List<String>,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Button(
            onClick = { expanded = true },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = Modifier.fillMaxWidth().height(36.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, fontSize = 12.sp) },
                    onClick = {
                        onSelected(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun TradeItemCard(
    trade: Trade,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    var expandedDetail by remember { mutableStateOf(false) }

    val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    val dateString = dateFormat.format(Date(trade.timestamp))

    val statusColor = when (trade.status.lowercase()) {
        "win" -> Color(0xFF10B981)
        "loss" -> Color(0xFFEF4444)
        else -> Color(0xFFFBBF24)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expandedDetail = !expandedDetail },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = statusColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = trade.status.uppercase(),
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = trade.pair,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = trade.direction.uppercase(),
                        fontWeight = FontWeight.SemiBold,
                        color = if (trade.direction.lowercase() == "long") Color(0xFF10B981) else Color(0xFFEF4444),
                        fontSize = 11.sp
                    )
                }

                Text(
                    text = String.format("$%.2f", trade.profitLoss),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (trade.profitLoss >= 0) Color(0xFF10B981) else Color(0xFFEF4444)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Setup: ${trade.setup} | ${trade.market}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = dateString,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Animated Detail View
            AnimatedVisibility(
                visible = expandedDetail,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            DetailRowLabel(label = "Entry Price", valStr = "${trade.entryPrice}")
                            DetailRowLabel(label = "Exit Price", valStr = "${trade.exitPrice}")
                            DetailRowLabel(label = "Stop Loss", valStr = "${trade.stopLoss}")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            DetailRowLabel(label = "Take Profit", valStr = "${trade.takeProfit}")
                            DetailRowLabel(label = "Risk %", valStr = "${trade.riskPercent}%")
                            DetailRowLabel(label = "R-Multiple", valStr = String.format("%.2fR", trade.rMultiple))
                        }
                    }

                    if (trade.notes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Catatan: ${trade.notes}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (trade.psychologyEntry.isNotEmpty() || trade.psychologyExit.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Psikologi: Entry [${trade.psychologyEntry}] / Exit [${trade.psychologyExit}]",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (trade.tradingViewLink.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Link TradingView: ${trade.tradingViewLink}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { /* Simulating launch link */ }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRowLabel(label: String, valStr: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valStr, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ==========================================
// VIEW 3: ANALYTICS VIEW
// ==========================================
@Composable
fun AnalyticsView(trades: List<Trade>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Analisis Performa",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // PnL Per Asset Group
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Profitabilitas Per Pasangan Aset (Pair)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    val pairStats = trades.groupBy { it.pair }
                        .mapValues { entry -> entry.value.sumOf { it.profitLoss } }
                        .toList()
                        .sortedByDescending { it.second }
                        .take(5)

                    HorizontalPerformanceBarChart(
                        labels = pairStats.map { it.first },
                        values = pairStats.map { it.second },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // PnL Per Setup
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Performa Berdasarkan Setup Strategi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    val setupStats = trades.groupBy { it.setup }
                        .mapValues { entry -> entry.value.sumOf { it.profitLoss } }
                        .toList()
                        .sortedByDescending { it.second }

                    HorizontalPerformanceBarChart(
                        labels = setupStats.map { it.first },
                        values = setupStats.map { it.second },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // PnL Per Trading Session
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Performa Sesi Perdagangan Global", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Parse Session (UTC Hour)
                    // Asia: 00:00 - 08:00 UTC
                    // London: 08:00 - 16:00 UTC
                    // New York: 16:00 - 24:00 UTC
                    val calendar = Calendar.getInstance()
                    val sessionStats = trades.groupBy { trade ->
                        calendar.timeInMillis = trade.timestamp
                        val hour = calendar.get(Calendar.HOUR_OF_DAY)
                        when (hour) {
                            in 0..7 -> "Sesi Asia"
                            in 8..15 -> "Sesi London"
                            else -> "Sesi New York"
                        }
                    }.mapValues { entry -> entry.value.sumOf { it.profitLoss } }
                        .toList()
                        .sortedByDescending { it.second }

                    HorizontalPerformanceBarChart(
                        labels = sessionStats.map { it.first },
                        values = sessionStats.map { it.second },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

// ==========================================
// VIEW 4: TRADING CALENDAR VIEW
// ==========================================
@Composable
fun TradingCalendarView(trades: List<Trade>) {
    val calendar = Calendar.getInstance()
    var currentYear by remember { mutableStateOf(calendar.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableStateOf(calendar.get(Calendar.MONTH)) }

    // Number of days in selected month
    val displayCalendar = remember(currentYear, currentMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }

    val monthDays = displayCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val startDayOfWeek = displayCalendar.get(Calendar.DAY_OF_WEEK) // 1 (Sun) to 7 (Sat)

    // Calculate aggregated trade PnL per day
    val dailyPnL = remember(trades, currentYear, currentMonth) {
        val tCal = Calendar.getInstance()
        val map = mutableMapOf<Int, Double>()
        trades.forEach { trade ->
            tCal.timeInMillis = trade.timestamp
            if (tCal.get(Calendar.YEAR) == currentYear && tCal.get(Calendar.MONTH) == currentMonth) {
                val day = tCal.get(Calendar.DAY_OF_MONTH)
                map[day] = (map[day] ?: 0.0) + trade.profitLoss
            }
        }
        map
    }

    var selectedDayTradesDialog by remember { mutableStateOf<List<Trade>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Trading Calendar Heatmap",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (currentMonth == 0) {
                        currentMonth = 11
                        currentYear--
                    } else {
                        currentMonth--
                    }
                }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Prev Month")
                }

                val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Ags", "Sep", "Okt", "Nov", "Des")
                Text(
                    text = "${monthNames[currentMonth]} $currentYear",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                IconButton(onClick = {
                    if (currentMonth == 11) {
                        currentMonth = 0
                        currentYear++
                    } else {
                        currentMonth++
                    }
                }) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next Month")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Weekday labels
        Row(modifier = Modifier.fillMaxWidth()) {
            val weekdays = arrayOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
            weekdays.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Calendar Grid
        val totalCells = 42
        val cells = remember(monthDays, startDayOfWeek) {
            val list = mutableListOf<Int?>()
            // Padding empty cells at start
            for (i in 1 until startDayOfWeek) {
                list.add(null)
            }
            // Real days
            for (i in 1..monthDays) {
                list.add(i)
            }
            // Padding empty cells at end
            while (list.size < totalCells) {
                list.add(null)
            }
            list
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cells) { day ->
                if (day == null) {
                    Spacer(modifier = Modifier.aspectRatio(1f))
                } else {
                    val pnl = dailyPnL[day]
                    val cellColor = when {
                        pnl == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        pnl > 0 -> Color(0xFF10B981).copy(alpha = 0.25f)
                        pnl < 0 -> Color(0xFFEF4444).copy(alpha = 0.25f)
                        else -> Color(0xFFFBBF24).copy(alpha = 0.25f)
                    }

                    val borderColor = when {
                        pnl == null -> Color.Transparent
                        pnl > 0 -> Color(0xFF10B981)
                        pnl < 0 -> Color(0xFFEF4444)
                        else -> Color(0xFFFBBF24)
                    }

                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .background(cellColor, shape = RoundedCornerShape(8.dp))
                            .border(
                                width = if (pnl != null) 1.5.dp else 0.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                // Filter trades on this clicked day
                                val tCal = Calendar.getInstance()
                                val dayTrades = trades.filter { trade ->
                                    tCal.timeInMillis = trade.timestamp
                                    tCal.get(Calendar.YEAR) == currentYear &&
                                            tCal.get(Calendar.MONTH) == currentMonth &&
                                            tCal.get(Calendar.DAY_OF_MONTH) == day
                                }
                                if (dayTrades.isNotEmpty()) {
                                    selectedDayTradesDialog = dayTrades
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$day",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (pnl != null) borderColor else MaterialTheme.colorScheme.onSurface
                            )
                            if (pnl != null) {
                                Text(
                                    text = String.format("$%.0f", pnl),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = borderColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedDayTradesDialog != null) {
        Dialog(onDismissRequest = { selectedDayTradesDialog = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Transaksi Tanggal Pilihan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(selectedDayTradesDialog!!) { trade ->
                            TradeItemCard(
                                trade = trade,
                                onDelete = {},
                                onEdit = {}
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { selectedDayTradesDialog = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Tutup")
                    }
                }
            }
        }
    }
}

// ==========================================
// VIEW 5: AI TRADING COACH VIEW
// ==========================================
@Composable
fun AICoachView(
    feedback: String?,
    isAnalyzing: Boolean,
    onAnalyze: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "AI Trading Coach",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Analisis Bias Psikologi & Kualitas Jurnal",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = { /* Help context dialog */ }) {
                Icon(Icons.Filled.Help, contentDescription = "Info AI Coach", tint = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onAnalyze,
            enabled = !isAnalyzing,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            if (isAnalyzing) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Menghubungkan ke Gemini AI & Memproses...")
            } else {
                Icon(imageVector = Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Mulai Analisis AI Coach", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // AI Advice Render Frame
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                if (feedback == null) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(54.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Ketuk tombol di atas untuk menganalisis kesalahan trading, mendeteksi revenge trading, FOMO, overtrading, dan mendapatkan saran peningkatan.",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = Color(0xFF10B981))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Rekomendasi AI Coach Aktif", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                Text(
                                    text = feedback,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// VIEW 6: MORE UTILITIES VIEW
// ==========================================
@Composable
fun UtilitiesView(
    viewModel: TradingJournalViewModel,
    plan: TradingPlan,
    logs: List<PsychologyLog>,
    calcResult: com.example.ui.viewmodel.CalculatorResult?
) {
    var utilitySubTab by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        ScrollableTabRow(
            selectedTabIndex = utilitySubTab,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            edgePadding = 0.dp
        ) {
            Tab(selected = utilitySubTab == 0, onClick = { utilitySubTab = 0 }) {
                Text("Kalkulator SL/Lots", modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = utilitySubTab == 1, onClick = { utilitySubTab = 1 }) {
                Text("Emosi & Psikologi", modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = utilitySubTab == 2, onClick = { utilitySubTab = 2 }) {
                Text("Trading Plan", modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = utilitySubTab == 3, onClick = { utilitySubTab = 3 }) {
                Text("Market News Feed", modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (utilitySubTab) {
                0 -> CalculatorSubView(viewModel = viewModel, plan = plan, calcResult = calcResult)
                1 -> PsychologySubView(viewModel = viewModel, logs = logs)
                2 -> TradingPlanSubView(viewModel = viewModel, plan = plan)
                3 -> NewsSubView()
            }
        }
    }
}

@Composable
fun CalculatorSubView(
    viewModel: TradingJournalViewModel,
    plan: TradingPlan,
    calcResult: com.example.ui.viewmodel.CalculatorResult?
) {
    var stopLossPips by remember { mutableStateOf("30") }
    var pipValue by remember { mutableStateOf("10") }
    var riskPercent by remember { mutableStateOf("1") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Position Size & Risk Calculator", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Text("Sesuaikan parameter Lot berdasarkan level Stop Loss untuk manajemen modal ketat.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = riskPercent,
                        onValueChange = { riskPercent = it },
                        label = { Text("Risiko Per Transaksi (%)", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = stopLossPips,
                        onValueChange = { stopLossPips = it },
                        label = { Text("Stop Loss (Pips / Tik)", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = pipValue,
                        onValueChange = { pipValue = it },
                        label = { Text("Nilai Per Pip (USD per Lot standar)", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Button(
                        onClick = {
                            viewModel.calculatePosition(
                                accountBalance = plan.initialCapital,
                                riskPercent = riskPercent.toDoubleOrNull() ?: 1.0,
                                stopLossPips = stopLossPips.toDoubleOrNull() ?: 30.0,
                                pipValue = pipValue.toDoubleOrNull() ?: 10.0,
                                pair = "Any"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Hitung Ukuran Lot")
                    }
                }
            }
        }

        if (calcResult != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Hasil Kalkulator Position Sizing", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        DetailRowLabel(label = "Saldo Rekening", valStr = String.format("$%.2f", plan.initialCapital))
                        DetailRowLabel(label = "Uang Berisiko (Risk Amount)", valStr = String.format("$%.2f", calcResult.riskAmount))
                        DetailRowLabel(label = "Rekomendasi Lot Size", valStr = String.format("%.3f Lot", calcResult.positionSizeLots))
                        DetailRowLabel(label = "Target RRR 1:2 (Reward Amount)", valStr = String.format("$%.2f", calcResult.rewardAmount))
                    }
                }
            }
        }
    }
}

@Composable
fun PsychologySubView(
    viewModel: TradingJournalViewModel,
    logs: List<PsychologyLog>
) {
    var mood by remember { mutableStateOf(5f) }
    var stress by remember { mutableStateOf(3f) }
    var confidence by remember { mutableStateOf(7f) }
    var fear by remember { mutableStateOf(3f) }
    var greed by remember { mutableStateOf(3f) }
    var discipline by remember { mutableStateOf(8f) }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Ulasan Emosi & Psikologi Harian", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Text("Menilai tingkat stres, ketakutan, dan disiplin membantu AI Coach memetakan korelasi emosi.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PsychologySlider(label = "Suasana Hati (Mood)", value = mood, onValueChange = { mood = it })
                    PsychologySlider(label = "Tingkat Stres", value = stress, onValueChange = { stress = it })
                    PsychologySlider(label = "Kepercayaan Diri (Confidence)", value = confidence, onValueChange = { confidence = it })
                    PsychologySlider(label = "Rasa Takut (Fear)", value = fear, onValueChange = { fear = it })
                    PsychologySlider(label = "Keserakahan (Greed)", value = greed, onValueChange = { greed = it })
                    PsychologySlider(label = "Kedisiplinan", value = discipline, onValueChange = { discipline = it })

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan Refleksi Diri", fontSize = 11.sp) },
                        placeholder = { Text("Apa bias emosi Anda hari ini? Adakah revenge trading?", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Button(
                        onClick = {
                            viewModel.addPsychologyLog(
                                mood = mood.toInt(),
                                stress = stress.toInt(),
                                confidence = confidence.toInt(),
                                fear = fear.toInt(),
                                greed = greed.toInt(),
                                discipline = discipline.toInt(),
                                note = note
                            )
                            note = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simpan Jurnal Psikologi")
                    }
                }
            }
        }

        // Histori Log Emosi
        item {
            Text("Histori Log Emosi", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        if (logs.isEmpty()) {
            item {
                Text("Belum ada log psikologi yang tercatat hari ini.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(logs) { log ->
                val dateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(dateFormat.format(Date(log.timestamp)), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Disiplin: ${log.discipline}/10", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Mood: ${log.mood} | Stres: ${log.stress} | Confidence: ${log.confidence} | Fear: ${log.fear} | Greed: ${log.greed}",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (log.note.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("\"${log.note}\"", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PsychologySlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${value.toInt()}/10", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..10f,
            steps = 8,
            modifier = Modifier.height(30.dp)
        )
    }
}

@Composable
fun TradingPlanSubView(
    viewModel: TradingJournalViewModel,
    plan: TradingPlan
) {
    var modalVal by remember { mutableStateOf(plan.initialCapital.toString()) }
    var riskVal by remember { mutableStateOf(plan.riskPerTradePercent.toString()) }
    var rulesVal by remember { mutableStateOf(plan.rules) }
    var targetVal by remember { mutableStateOf(plan.monthlyTargetPercent.toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Pengaturan Rencana & Aturan Trading", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Text("Formula dan target bulanan yang menjadi batasan disiplin sistem Anda.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = modalVal,
                        onValueChange = { modalVal = it },
                        label = { Text("Modal Utama Rekening ($)", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = riskVal,
                        onValueChange = { riskVal = it },
                        label = { Text("Maksimum Risiko Per Trade (%)", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = targetVal,
                        onValueChange = { targetVal = it },
                        label = { Text("Target Bulanan (%)", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = rulesVal,
                        onValueChange = { rulesVal = it },
                        label = { Text("Aturan Utama Kedisiplinan", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        maxLines = 5
                    )

                    Button(
                        onClick = {
                            val newPlan = plan.copy(
                                initialCapital = modalVal.toDoubleOrNull() ?: 10000.0,
                                riskPerTradePercent = riskVal.toDoubleOrNull() ?: 1.0,
                                monthlyTargetPercent = targetVal.toDoubleOrNull() ?: 20.0,
                                rules = rulesVal
                            )
                            viewModel.saveTradingPlan(newPlan)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simpan Rencana Trading")
                    }
                }
            }
        }
    }
}

@Composable
fun NewsSubView() {
    val newsList = remember {
        listOf(
            MockNews("08:30 UTC", "USD", "Pernyataan Tingkat Suku Bunga Federal Reserve", "Sangat Tinggi (High-Impact)", Color(0xFFEF4444)),
            MockNews("13:45 UTC", "EUR", "Konferensi Pers Kebijakan Suku Bunga ECB", "Sangat Tinggi (High-Impact)", Color(0xFFEF4444)),
            MockNews("14:30 UTC", "USD", "Indeks Harga Konsumen (CPI) Bulanan (MoM)", "Sangat Tinggi (High-Impact)", Color(0xFFEF4444)),
            MockNews("15:00 UTC", "GBP", "Indeks Manufaktur PMI S&P Global", "Sedang (Medium-Impact)", Color(0xFFFBBF24)),
            MockNews("Besok", "BTC", "Penyesuaian Kesulitan Penambangan Bitcoin Network", "Rendah (Low-Impact)", Color(0xFF3B82F6))
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Kalender Ekonomi & Berita Volatilitas", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Text("Menghindari open posisi 30 menit sebelum event High-Impact untuk proteksi saldo.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        items(newsList) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.5f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(item.currency, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(item.time, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    }

                    Box(
                        modifier = Modifier
                            .background(item.impactColor.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(item.impact, color = item.impactColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

data class MockNews(val time: String, val currency: String, val title: String, val impact: String, val impactColor: Color)

// ==========================================
// MOCK POPUP DIALOGS
// ==========================================
@Composable
fun SimulationImportDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Import Log Perdagangan", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Sistem mendukung impor dari MT4/MT5 statements, TradingView export CSV, Binance History, OKX, dan Bybit secara offline.",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Pilih Berkas CSV / Excel")
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        }
    }
}

@Composable
fun SimulationExportDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Ekspor Data Transaksi", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Buat laporan kustom untuk review mingguan, portofolio investor, atau pajak.",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Excel")
                    }
                    Button(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("PDF")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    Text("JSON Backup")
                }
            }
        }
    }
}

// ==========================================
// FORM DIALOG: ADD/EDIT TRADE
// ==========================================
@Composable
fun TradeFormDialog(
    onDismiss: () -> Unit,
    onSubmit: (Trade) -> Unit
) {
    var pair by remember { mutableStateOf("EURUSD") }
    var market by remember { mutableStateOf("Forex") }
    var direction by remember { mutableStateOf("Long") }
    var setup by remember { mutableStateOf("Breakout") }
    var entryPrice by remember { mutableStateOf("1.0820") }
    var exitPrice by remember { mutableStateOf("1.0880") }
    var sl by remember { mutableStateOf("1.0790") }
    var tp by remember { mutableStateOf("1.0920") }
    var lots by remember { mutableStateOf("1.0") }
    var riskPct by remember { mutableStateOf("1.0") }
    var profitLoss by remember { mutableStateOf("600.00") }
    var status by remember { mutableStateOf("Win") }
    var notes by remember { mutableStateOf("") }
    var psikoEntry by remember { mutableStateOf("") }
    var psikoExit by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 550.dp)
                .padding(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Catat Jurnal Transaksi Baru",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("form_title")
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pair,
                        onValueChange = { pair = it },
                        label = { Text("Aset / Pair", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f).testTag("input_pair")
                    )
                    OutlinedTextField(
                        value = lots,
                        onValueChange = { lots = it },
                        label = { Text("Lot Size", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterDropdownButton(
                        label = "Market: $market",
                        options = listOf("Forex", "Crypto", "Stock", "Commodity", "Index"),
                        onSelected = { market = it },
                        modifier = Modifier.weight(1f)
                    )
                    FilterDropdownButton(
                        label = "Setup: $setup",
                        options = listOf("Breakout", "Pullback", "Scalping", "Swing", "Position"),
                        onSelected = { setup = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterDropdownButton(
                        label = "Arah: $direction",
                        options = listOf("Long", "Short"),
                        onSelected = { direction = it },
                        modifier = Modifier.weight(1f)
                    )
                    FilterDropdownButton(
                        label = "Status: $status",
                        options = listOf("Win", "Loss", "Break Even"),
                        onSelected = { status = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = entryPrice,
                        onValueChange = { entryPrice = it },
                        label = { Text("Entry Price", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = exitPrice,
                        onValueChange = { exitPrice = it },
                        label = { Text("Exit Price", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sl,
                        onValueChange = { sl = it },
                        label = { Text("Stop Loss", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tp,
                        onValueChange = { tp = it },
                        label = { Text("Take Profit", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = profitLoss,
                        onValueChange = { profitLoss = it },
                        label = { Text("Profit / Loss ($)", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f).testTag("input_profit_loss")
                    )
                    OutlinedTextField(
                        value = riskPct,
                        onValueChange = { riskPct = it },
                        label = { Text("Risiko %", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Review Teknikal", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = psikoEntry,
                    onValueChange = { psikoEntry = it },
                    label = { Text("Kondisi Emosi Saat Entry (Mood)", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = psikoExit,
                    onValueChange = { psikoExit = it },
                    label = { Text("Kondisi Emosi Saat Exit", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val entPrice = entryPrice.toDoubleOrNull() ?: 0.0
                            val exPrice = exitPrice.toDoubleOrNull() ?: 0.0
                            val slPrice = sl.toDoubleOrNull() ?: 0.0
                            val tpPrice = tp.toDoubleOrNull() ?: 0.0

                            // Calculate simplified R-Multiple: (Exit - Entry) / (Entry - SL)
                            val riskInDistance = kotlin.math.abs(entPrice - slPrice)
                            val gainInDistance = exPrice - entPrice
                            val rMult = if (riskInDistance > 0) gainInDistance / riskInDistance else 0.0

                            onSubmit(
                                Trade(
                                    pair = pair,
                                    market = market,
                                    direction = direction,
                                    setup = setup,
                                    entryPrice = entPrice,
                                    exitPrice = exPrice,
                                    stopLoss = slPrice,
                                    takeProfit = tpPrice,
                                    lotSize = lots.toDoubleOrNull() ?: 1.0,
                                    riskPercent = riskPct.toDoubleOrNull() ?: 1.0,
                                    profitLoss = profitLoss.toDoubleOrNull() ?: 0.0,
                                    rMultiple = rMult,
                                    status = status,
                                    notes = notes,
                                    psychologyEntry = psikoEntry,
                                    psychologyExit = psikoExit
                                )
                            )
                        },
                        modifier = Modifier.testTag("submit_trade_button")
                    ) {
                        Text("Simpan Trade")
                    }
                }
            }
        }
    }
}

// ==========================================
// DUMMY SEED ENGINE
// ==========================================
fun seedDemoData(viewModel: TradingJournalViewModel) {
    val demoTrades = listOf(
        Trade(
            timestamp = System.currentTimeMillis() - 86400000 * 5, // 5 days ago
            pair = "EURUSD",
            market = "Forex",
            direction = "Long",
            setup = "Pullback",
            entryPrice = 1.0820,
            exitPrice = 1.0890,
            stopLoss = 1.0790,
            takeProfit = 1.0920,
            lotSize = 1.0,
            riskPercent = 1.0,
            profitLoss = 700.0,
            rMultiple = 2.33,
            status = "Win",
            notes = "Rebound kuat di level support daily h4. Sangat disiplin.",
            psychologyEntry = "Tenang, percaya diri",
            psychologyExit = "Sangat puas, TP tereksekusi"
        ),
        Trade(
            timestamp = System.currentTimeMillis() - 86400000 * 4, // 4 days ago
            pair = "BTCUSD",
            market = "Crypto",
            direction = "Short",
            setup = "Breakout",
            entryPrice = 67200.0,
            exitPrice = 66100.0,
            stopLoss = 67800.0,
            takeProfit = 65000.0,
            lotSize = 0.5,
            riskPercent = 2.0,
            profitLoss = 550.0,
            rMultiple = 1.83,
            status = "Win",
            notes = "Breakout support minor h1 setelah konsolidasi panjang.",
            psychologyEntry = "Fokus",
            psychologyExit = "Tenang"
        ),
        Trade(
            timestamp = System.currentTimeMillis() - 86400000 * 3, // 3 days ago
            pair = "XAUUSD",
            market = "Commodity",
            direction = "Long",
            setup = "Swing",
            entryPrice = 2345.0,
            exitPrice = 2335.0,
            stopLoss = 2335.0,
            takeProfit = 2370.0,
            lotSize = 0.8,
            riskPercent = 1.5,
            profitLoss = -800.0,
            rMultiple = -1.0,
            status = "Loss",
            notes = "Terkena stop loss akibat lonjakan berita volatilitas tinggi.",
            psychologyEntry = "Sedikit FOMO",
            psychologyExit = "Kecewa tapi menerima resiko"
        ),
        Trade(
            timestamp = System.currentTimeMillis() - 86400000 * 2, // 2 days ago
            pair = "US500",
            market = "Index",
            direction = "Long",
            setup = "Scalping",
            entryPrice = 5430.0,
            exitPrice = 5442.0,
            stopLoss = 5422.0,
            takeProfit = 5450.0,
            lotSize = 2.0,
            riskPercent = 1.0,
            profitLoss = 240.0,
            rMultiple = 1.2,
            status = "Win",
            notes = "Sesi New York rebound dari Pivot harian.",
            psychologyEntry = "Fokus tinggi",
            psychologyExit = "Tenang, trailing stop"
        ),
        Trade(
            timestamp = System.currentTimeMillis() - 86400000 * 1, // 1 day ago
            pair = "EURUSD",
            market = "Forex",
            direction = "Short",
            setup = "Pullback",
            entryPrice = 1.0850,
            exitPrice = 1.0851,
            stopLoss = 1.0890,
            takeProfit = 1.0760,
            lotSize = 1.0,
            riskPercent = 1.0,
            profitLoss = 0.0,
            rMultiple = 0.0,
            status = "Break Even",
            notes = "Sinyal melemah sebelum rilis FOMC, close manual di breakeven.",
            psychologyEntry = "Sedikit khawatir",
            psychologyExit = "Lega mengamankan modal"
        )
    )

    demoTrades.forEach { viewModel.addTrade(it) }
    viewModel.addPsychologyLog(8, 2, 9, 2, 3, 9, "Trading berjalan sangat lancar. Mengikuti aturan stop-loss dengan patuh.")
}
