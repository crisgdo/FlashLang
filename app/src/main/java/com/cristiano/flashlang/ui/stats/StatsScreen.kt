package com.cristiano.flashlang.ui.stats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristiano.flashlang.ui.components.OnyxFilterChip
import com.cristiano.flashlang.ui.components.OnyxHairlineCard
import com.cristiano.flashlang.ui.components.OnyxHorizontalDivider
import com.cristiano.flashlang.ui.components.OnyxVerticalDivider
import com.cristiano.flashlang.ui.theme.ArchivoFontFamily
import com.cristiano.flashlang.ui.theme.onyxColors
import kotlin.math.abs

@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshStats()
    }

    Scaffold(
        topBar = {
            StatsTopAppBar(
                onBack = onBack,
                selectedPeriod = state.selectedPeriod,
                onSelectPeriod = viewModel::selectPeriod,
            )
        },
        containerColor = MaterialTheme.onyxColors.canvas,
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val activeBars = when (state.selectedPeriod) {
                StatsPeriod.THIS_WEEK -> state.weeklyBars
                StatsPeriod.THIS_MONTH -> state.monthlyBars
            }

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Cabeçalho assimétrico em duas camadas (Swiss Hairline Telemetry)
                TelemetryHeader(
                    retentionRate = state.retentionRate,
                    reviewedToday = state.reviewedToday,
                    streakDays = state.streakDays,
                    masteredCount = state.masteredCount,
                )

                // 2. Gráfico de atividade em hastes finas (semanal / mensal responsivo)
                ActivityChartCard(
                    bars = activeBars,
                    totalPeriodReviews = state.totalPeriodReviews,
                    period = state.selectedPeriod,
                )

                // 3. Distribuição do aprendizado na escala tonal Onyx + nota SM-2 externa
                LearningDistributionSection(
                    totalCards = state.totalCards,
                    newCount = state.newCount,
                    learningCount = state.learningCount,
                    masteredCount = state.masteredCount,
                    newPercentage = state.newPercentage,
                    learningPercentage = state.learningPercentage,
                    masteredPercentage = state.masteredPercentage,
                )

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatsTopAppBar(
    onBack: () -> Unit,
    selectedPeriod: StatsPeriod,
    onSelectPeriod: (StatsPeriod) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Voltar",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Estatísticas",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = ArchivoFontFamily,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
        ) {
            StatsPeriod.entries.forEach { period ->
                OnyxFilterChip(
                    label = period.label,
                    selected = period == selectedPeriod,
                    onClick = { onSelectPeriod(period) },
                )
            }
        }
    }
}

@Composable
private fun TelemetryHeader(
    retentionRate: Int,
    reviewedToday: Int,
    streakDays: Int,
    masteredCount: Int,
) {
    val onyx = MaterialTheme.onyxColors
    val cardShape = RoundedCornerShape(14.dp)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Camada 1: Retenção (%) + Revisados hoje
        OnyxHairlineCard(
            shape = cardShape,
            containerColor = onyx.canvas,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "RETENÇÃO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "$retentionRate%",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = ArchivoFontFamily,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 40.sp,
                            letterSpacing = (-1.2).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "taxa de acerto",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OnyxVerticalDivider(color = onyx.hairlineBorder)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "REVISADOS HOJE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = reviewedToday.toString(),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = ArchivoFontFamily,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 40.sp,
                            letterSpacing = (-1.0).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "cards estudados",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Camada 2: Faixa fina horizontal (Sequência | Dominados)
        OnyxHairlineCard(
            shape = cardShape,
            containerColor = onyx.canvas,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Whatshot,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sequência",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "dias seguidos",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "$streakDays ${if (streakDays == 1) "dia" else "dias"}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ArchivoFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                OnyxVerticalDivider(color = onyx.hairlineBorder)

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dominados",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "intervalo ≥ 21d",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = masteredCount.toString(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ArchivoFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityChartCard(
    bars: List<DailyBarData>,
    totalPeriodReviews: Int,
    period: StatsPeriod,
) {
    val onyx = MaterialTheme.onyxColors
    val isWeekly = period == StatsPeriod.THIS_WEEK

    OnyxHairlineCard(
        shape = RoundedCornerShape(14.dp),
        containerColor = onyx.canvas,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (isWeekly) "Atividade semanal" else "Atividade mensal",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$totalPeriodReviews ${if (totalPeriodReviews == 1) "revisão realizada" else "revisões realizadas"}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (bars.isNotEmpty()) {
                val stemAreaHeight = 96.dp
                val stemWidth = if (isWeekly) 8.dp else 4.dp
                val dotSize = if (isWeekly) 4.dp else 2.5.dp
                val peakIndex = bars.indexOfFirst { it.count > 0 && it.count == bars.maxOfOrNull { b -> b.count } }
                val todayIndex = bars.indexOfFirst { it.isToday }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(stemAreaHeight),
                    ) {
                        // Linha tracejada horizontal de referência no ponto médio
                        val dashColor = onyx.hairlineBorder
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .align(Alignment.Center),
                        ) {
                            drawLine(
                                color = dashColor,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            bars.forEachIndexed { index, bar ->
                                val showCount = if (isWeekly) {
                                    bar.count > 0
                                } else {
                                    bar.count > 0 && (
                                        index == todayIndex ||
                                            (index == peakIndex && (todayIndex < 0 || abs(peakIndex - todayIndex) >= 3))
                                        )
                                }

                                ActivityStemColumn(
                                    bar = bar,
                                    stemWidth = stemWidth,
                                    dotSize = dotSize,
                                    showCount = showCount,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    OnyxHorizontalDivider(color = onyx.hairlineBorder)

                    Spacer(Modifier.height(8.dp))

                    // Eixo X responsivo sem corte ou sobreposição
                    if (isWeekly) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            bars.forEach { bar ->
                                Text(
                                    text = bar.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (bar.isToday) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (bar.isToday) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        val lastDay = bars.size
                        val anchorDays = setOf(1, 8, 15, 22, lastDay)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            bars.forEachIndexed { index, bar ->
                                val dayNumber = index + 1
                                val isAnchor = dayNumber in anchorDays
                                Text(
                                    text = if (isAnchor) dayNumber.toString() else "",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (bar.isToday) FontWeight.SemiBold else FontWeight.Normal,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (bar.isToday) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityStemColumn(
    bar: DailyBarData,
    stemWidth: androidx.compose.ui.unit.Dp,
    dotSize: androidx.compose.ui.unit.Dp,
    showCount: Boolean,
    modifier: Modifier = Modifier,
) {
    val onyx = MaterialTheme.onyxColors
    val animatedHeightRatio by animateFloatAsState(
        targetValue = bar.heightRatio,
        animationSpec = tween(durationMillis = 360),
        label = "stemHeight",
    )

    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (bar.count > 0 && animatedHeightRatio > 0f) {
            if (showCount) {
                Text(
                    text = bar.count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ArchivoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (bar.isToday) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.height(4.dp))
            }
            Box(
                modifier = Modifier
                    .width(stemWidth)
                    .height(64.dp * animatedHeightRatio)
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                    .background(
                        if (bar.isToday) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        },
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(onyx.chartEmptyDot),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearningDistributionSection(
    totalCards: Int,
    newCount: Int,
    learningCount: Int,
    masteredCount: Int,
    newPercentage: Int,
    learningPercentage: Int,
    masteredPercentage: Int,
) {
    val onyx = MaterialTheme.onyxColors
    val segments = listOf(
        newCount to onyx.chartNew,
        learningCount to onyx.chartLearning,
        masteredCount to onyx.chartMastered,
    ).filter { it.first > 0 }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OnyxHairlineCard(
            shape = RoundedCornerShape(14.dp),
            containerColor = onyx.canvas,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Distribuição do aprendizado",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Total de $totalCards ${if (totalCards == 1) "card cadastrado" else "cards cadastrados"}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Barra segmentada proporcional na escala tonal Onyx (sem fatias falsas para count == 0)
                if (segments.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(onyx.canvas),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        segments.forEach { (count, color) ->
                            Box(
                                modifier = Modifier
                                    .weight(count.toFloat())
                                    .fillMaxHeight()
                                    .background(color),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(onyx.hairlineBorder),
                    )
                }

                Column {
                    DistributionLegendItem(
                        color = onyx.chartNew,
                        label = "Novos",
                        count = newCount,
                        percentage = newPercentage,
                    )
                    OnyxHorizontalDivider(color = onyx.subtleRule)
                    DistributionLegendItem(
                        color = onyx.chartLearning,
                        label = "Em aprendizado",
                        count = learningCount,
                        percentage = learningPercentage,
                    )
                    OnyxHorizontalDivider(color = onyx.subtleRule)
                    DistributionLegendItem(
                        color = onyx.chartMastered,
                        label = "Dominados",
                        count = masteredCount,
                        percentage = masteredPercentage,
                    )
                }
            }
        }

        // Nota SM-2 solta fora do card (sem caixa aninhada)
        Text(
            text = "Cartões dominados possuem intervalo consolidado ≥ 21 dias.",
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun DistributionLegendItem(
    color: Color,
    label: String,
    count: Int,
    percentage: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = "$count ($percentage%)",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
