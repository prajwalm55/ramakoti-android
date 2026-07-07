package com.ramakoti.app.ui.statistics

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramakoti.app.R
import com.ramakoti.app.core.util.CountFormatter
import com.ramakoti.app.core.util.DurationFormatter
import com.ramakoti.app.domain.model.DailyTotal
import com.ramakoti.app.domain.model.StatsRange
import com.ramakoti.app.ui.components.BarChart
import com.ramakoti.app.ui.components.BarDatum
import com.ramakoti.app.ui.components.RamakotiCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatisticsScreen(viewModel: StatisticsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.stats_title),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(12.dp))

        RangeChips(current = state.range, onSelect = viewModel::setRange)
        Spacer(Modifier.height(16.dp))

        ChartCard(range = state.range, buckets = state.buckets)
        Spacer(Modifier.height(16.dp))

        SummaryGrid(summary = state.summary)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RangeChips(current: StatsRange, onSelect: (StatsRange) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatsRange.entries.forEach { range ->
            FilterChip(
                selected = range == current,
                onClick = { onSelect(range) },
                label = { Text(range.label()) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    }
}

@Composable
private fun ChartCard(range: StatsRange, buckets: List<DailyTotal>) {
    RamakotiCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Text(
                text = range.label(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            if (buckets.isEmpty() || buckets.all { it.count == 0 }) {
                Text(
                    text = stringResource(R.string.stats_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                BarChart(
                    data = buckets.map { BarDatum(label = it.date.axisLabel(range), value = it.count) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 240.dp
                )
            }
        }
    }
}

@Composable
private fun SummaryGrid(summary: com.ramakoti.app.domain.model.StatisticsSummary) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SummaryTile(
            label = stringResource(R.string.stats_total_chants),
            value = CountFormatter.format(summary.totalCount),
            modifier = Modifier.weight(1f)
        )
        SummaryTile(
            label = stringResource(R.string.stats_total_sessions),
            value = CountFormatter.format(summary.totalSessions),
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(12.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SummaryTile(
            label = stringResource(R.string.stats_total_duration),
            value = DurationFormatter.format(summary.totalDurationMs),
            modifier = Modifier.weight(1f)
        )
        SummaryTile(
            label = stringResource(R.string.stats_average_per_day),
            value = CountFormatter.format(summary.averagePerActiveDay),
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(12.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SummaryTile(
            label = stringResource(R.string.stats_streak),
            value = stringResource(R.string.stats_days, summary.currentStreakDays),
            modifier = Modifier.weight(1f)
        )
        SummaryTile(
            label = stringResource(R.string.stats_best_day),
            value = summary.bestDay?.let { CountFormatter.format(it.count) } ?: "—",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier) {
    RamakotiCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun StatsRange.label(): String = stringResource(
    when (this) {
        StatsRange.DAILY -> R.string.stats_range_daily
        StatsRange.WEEKLY -> R.string.stats_range_weekly
        StatsRange.MONTHLY -> R.string.stats_range_monthly
        StatsRange.YEARLY -> R.string.stats_range_yearly
    }
)

private val isoFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

/** Turn a bucket date into a short axis label appropriate for [range]. */
private fun String.axisLabel(range: StatsRange): String = runCatching {
    val date = LocalDate.parse(this, isoFormatter)
    when (range) {
        StatsRange.DAILY -> "${date.dayOfMonth}"
        StatsRange.WEEKLY -> "${date.monthValue}/${date.dayOfMonth}"
        StatsRange.MONTHLY -> date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        StatsRange.YEARLY -> "${date.year}"
    }
}.getOrElse { this }
