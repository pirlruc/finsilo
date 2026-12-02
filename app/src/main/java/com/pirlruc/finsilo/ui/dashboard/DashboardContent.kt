package com.pirlruc.finsilo.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pirlruc.finsilo.R
import com.pirlruc.finsilo.domain.entitlement.Entitlements
import com.pirlruc.finsilo.domain.entitlement.FlagEntitlements
import com.pirlruc.finsilo.domain.model.DashboardReport
import com.pirlruc.finsilo.domain.model.HistoryRange
import com.pirlruc.finsilo.domain.model.PriceAlertThreshold
import com.pirlruc.finsilo.domain.model.RatingAlertPref
import com.pirlruc.finsilo.domain.model.TwrReport
import com.pirlruc.finsilo.domain.model.TwrSplit
import com.pirlruc.finsilo.domain.performance.FireAssumptions
import com.pirlruc.finsilo.ui.formatEur
import com.pirlruc.finsilo.ui.formatPercent
import com.pirlruc.finsilo.ui.formatSignedEur
import com.pirlruc.finsilo.ui.importcsv.BrokerImportCard
import com.pirlruc.finsilo.ui.importcsv.BrokerImportUiState

@Composable
internal fun DashboardContent(
    report: DashboardReport,
    range: HistoryRange,
    statusMessage: String?,
    thresholds: Map<String, PriceAlertThreshold>,
    ratingPrefs: Map<String, RatingAlertPref>,
    onRangeSelected: (HistoryRange) -> Unit,
    holdings: HoldingActions,
    importState: BrokerImportUiState? = null,
    importNav: ImportNavActions? = null,
    section: HomeSection = HomeSection.ALL,
    transactions: List<com.pirlruc.finsilo.domain.model.Transaction> = emptyList(),
    assets: List<com.pirlruc.finsilo.domain.model.Asset> = emptyList(),
    performance: PerformanceSummary? = null,
    entitlements: Entitlements = FlagEntitlements(false),
    fire: FireAssumptions = FireAssumptions.defaults(),
    onFire: (FireAssumptions) -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (statusMessage != null) {
            Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        report.warnings.forEach { warning ->
            Text(warning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (shows(section, HomeSection.OVERVIEW)) {
            OverviewColumn(report, range, onRangeSelected, performance)
        }
        if (shows(section, HomeSection.HOLDINGS)) {
            HoldingsColumn(report, thresholds, ratingPrefs, holdings, transactions, assets)
        }
        if (shows(section, HomeSection.INSIGHTS)) {
            InsightsColumn(report, transactions, assets, performance, entitlements, fire, onFire)
        }
        if (shows(section, HomeSection.OVERVIEW) && importState != null && importNav != null) {
            BrokerImportCard(
                state = importState,
                onImportCsvs = importNav.onImportCsvs,
                onPickerBusy = importNav.onPickerBusy,
                onQuoteSymbol = importNav.onQuoteSymbol,
                onConfirmReview = importNav.onConfirmReview,
                onCancelReview = importNav.onCancelReview,
                onPickerError = importNav.onPickerError,
            )
        }
    }
}

@Composable
internal fun SummaryColumn(report: DashboardReport) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MetricCard(
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(R.string.metric_portfolio),
            value = formatEur(report.allocation.totalValueEur),
            caption = stringResource(R.string.metric_as_of, report.asOf),
            description = stringResource(R.string.metric_nav_desc, formatEur(report.allocation.totalValueEur)),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val pnl = report.allocation.unrealizedPnlEur
            MetricCard(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.metric_unrealized),
                value = formatSignedEur(pnl),
                caption = stringResource(if (pnl.signum() >= 0) R.string.metric_open_gains else R.string.metric_open_losses),
                valueColor = signedAmountColor(pnl),
                description = stringResource(R.string.metric_unrealized_desc, formatSignedEur(pnl)),
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.metric_invested),
                value = formatEur(report.allocation.contributedEur),
                caption = stringResource(R.string.metric_capital_in),
                description = stringResource(R.string.metric_invested_desc, formatEur(report.allocation.contributedEur)),
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.metric_return),
                value = formatSignedEur(report.allocation.totalGainEur),
                caption = stringResource(R.string.metric_gain),
                valueColor = signedAmountColor(report.allocation.totalGainEur),
                description = stringResource(R.string.metric_return_desc, formatSignedEur(report.allocation.totalGainEur)),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.metric_twr),
                value = formatPercent(report.twr.twrPercent),
                caption = twrCaption(
                    report.twr,
                    none = stringResource(R.string.twr_none),
                    counted = stringResource(R.string.twr_count, report.twr.subPeriods.size),
                    externalBuy = stringResource(R.string.twr_buy),
                    withdrawal = stringResource(R.string.twr_withdrawal),
                ),
                valueColor = signedAmountColor(report.twr.twrPercent),
                description = stringResource(R.string.metric_twr_desc, formatPercent(report.twr.twrPercent)),
            )
        }
    }
}

@Composable
internal fun MetricCard(
    modifier: Modifier,
    label: String,
    value: String,
    caption: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    description: String = "$label $value",
) {
    Card(
        modifier.semantics { contentDescription = description },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = valueColor)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun shows(section: HomeSection, part: HomeSection): Boolean = section == part || section == HomeSection.ALL

@Composable
private fun OverviewColumn(
    report: DashboardReport,
    range: HistoryRange,
    onRangeSelected: (HistoryRange) -> Unit,
    performance: PerformanceSummary?,
) {
    SummaryColumn(report)
    performance?.let { PerformanceLine(it.xirr, it.benchmark) }
    CapitalCard(report.allocation)
    HistoryCard(report.history, range, onRangeSelected)
}

@Composable
private fun HoldingsColumn(
    report: DashboardReport,
    thresholds: Map<String, PriceAlertThreshold>,
    ratingPrefs: Map<String, RatingAlertPref>,
    holdings: HoldingActions,
    transactions: List<com.pirlruc.finsilo.domain.model.Transaction>,
    assets: List<com.pirlruc.finsilo.domain.model.Asset>,
) {
    HoldingsBrowser(
        holdings = report.allocation.holdings,
        cashEur = report.allocation.cashEur,
        thresholds = thresholds,
        ratingPrefs = ratingPrefs,
        actions = holdings,
        transactions = transactions,
        assets = assets,
    )
}

@Composable
private fun InsightsColumn(
    report: DashboardReport,
    transactions: List<com.pirlruc.finsilo.domain.model.Transaction>,
    assets: List<com.pirlruc.finsilo.domain.model.Asset>,
    performance: PerformanceSummary?,
    entitlements: Entitlements,
    fire: FireAssumptions,
    onFire: (FireAssumptions) -> Unit,
) {
    AllocationCard(report.allocation.slices, report.allocation.totalValueEur)
    RebalanceCard(report.allocation.slices, report.allocation.totalValueEur)
    PremiumInsightCards(
        report.allocation.slices,
        report.allocation.totalValueEur,
        transactions,
        report.asOf,
        entitlements,
        report.allocation.holdings,
        fire,
        onFire,
    )
    if (report.yoc.isNotEmpty()) YocCard(report.yoc)
    if (report.signals.isNotEmpty()) SignalsCard(report.signals)
    MaisValiasPreview(transactions, assets, report.asOf.year)
    performance?.let { PerformanceLine(it.dividends, it.taxNote) }
}

@Composable
internal fun PerformanceLine(primary: String, secondary: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(primary, style = MaterialTheme.typography.bodyMedium)
        Text(secondary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun twrCaption(
    report: TwrReport,
    none: String = "0 sub-period(s)",
    counted: String? = null,
    externalBuy: String = "external buy",
    withdrawal: String = "withdrawal",
): String {
    val periods = report.subPeriods
    if (periods.isEmpty()) return none
    val span = "${periods.first().from}–${periods.last().to}"
    val splits = periods.mapNotNull { it.split }.distinct()
    val splitLabel = splits.takeIf { it.isNotEmpty() }?.joinToString {
        when (it) {
            TwrSplit.EXTERNAL_BUY -> externalBuy
            TwrSplit.WITHDRAWAL -> withdrawal
        }
    }
    val label = counted ?: "${periods.size} sub-period(s)"
    return listOfNotNull(label, span, splitLabel).joinToString(" · ")
}
