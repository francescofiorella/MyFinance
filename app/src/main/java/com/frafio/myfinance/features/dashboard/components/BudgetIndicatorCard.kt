package com.frafio.myfinance.features.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.MonthlyAnnualToggle
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.doubleToPrice

// Longer than the wave can ever be, so that the dash never repeats.
private const val MAX_WAVE_LENGTH_PX = 10_000f

// Below this the trimmed wave has nothing left to draw, so the bar stays empty.
private const val MIN_WAVE_PROGRESS = 0.03f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetIndicatorCard(
    monthShown: Boolean,
    thisMonthSum: Double,
    thisYearSum: Double,
    monthlyBudget: Double,
    onToggleMonthShown: (Boolean) -> Unit
) {
    val amount = if (monthShown) thisMonthSum else thisYearSum
    val totalBudget = if (monthShown) monthlyBudget else monthlyBudget * 12

    Box(
        modifier = Modifier
            .widthIn(max = BottomSheetDefaults.SheetMaxWidth),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .padding(top = 48.dp, bottom = 64.dp),
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = doubleToPrice(amount),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (monthlyBudget > 0.0) TextAlign.Start else TextAlign.Center
            )

            if (monthlyBudget > 0.0) {
                val strokeWidth = with(LocalDensity.current) {
                    12.dp.toPx()
                }
                val stroke = remember(strokeWidth) {
                    Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                    )
                }
                // The library starts the wave slightly too early and clips its cap: skip that first bit.
                val trimLength = with(LocalDensity.current) {
                    1.dp.toPx()
                }
                val waveStroke = remember(strokeWidth, trimLength) {
                    Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            intervals = floatArrayOf(MAX_WAVE_LENGTH_PX, trimLength),
                            phase = MAX_WAVE_LENGTH_PX
                        )
                    )
                }
                val progress = (amount / totalBudget).toFloat()
                val animatedProgress by animateFloatAsState(
                    targetValue = progress.coerceIn(0f, 1f),
                    animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
                    label = "progressAnimation"
                )
                // Slow, as it follows the bar's slow progress animation.
                val progressColor by animateColorAsState(
                    targetValue = if (progress <= 1f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
                    label = "progressColor"
                )

                LinearWavyProgressIndicator(
                    color = progressColor,
                    stopSize = 8.dp,
                    amplitude = { 0.93f },
                    waveSpeed = 0.dp,
                    stroke = waveStroke,
                    trackStroke = stroke,
                    progress = { if (animatedProgress >= MIN_WAVE_PROGRESS) animatedProgress else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .height(26.dp)
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.expenses_budget),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = doubleToPrice(totalBudget),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                MonthlyAnnualToggle(
                    modifier = Modifier.padding(top = 16.dp),
                    monthShown = monthShown,
                    onMonthShownChange = onToggleMonthShown
                )
            } else {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.this_month),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BudgetIndicatorCardPreview() {
    MyFinanceTheme {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BudgetIndicatorCard(
                monthShown = true,
                thisMonthSum = 450.0,
                thisYearSum = 5400.0,
                monthlyBudget = 1000.0,
                onToggleMonthShown = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NoBudgetIndicatorCardPreview() {
    MyFinanceTheme {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BudgetIndicatorCard(
                monthShown = true,
                thisMonthSum = 450.0,
                thisYearSum = 5400.0,
                monthlyBudget = 0.0,
                onToggleMonthShown = {}
            )
        }
    }
}