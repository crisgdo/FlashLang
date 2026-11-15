package com.cristiano.flashlang.ui.stats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val ColorNovosDark = Color(0xFF38BDF8)
private val ColorNovosLight = Color(0xFF0284C7)
private val ColorEmAprendizadoDark = Color(0xFFFBBF24)
private val ColorEmAprendizadoLight = Color(0xFFD97706)
private val ColorDominadosDark = Color(0xFF4ADE80)
private val ColorDominadosLight = Color(0xFF16A34A)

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
        containerColor = MaterialTheme.colorScheme.background,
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
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Grade de Métricas Principais (2x2)
                KeyMetricsGrid(
                    reviewedToday = state.reviewedToday,
                    streakDays = state.streakDays,
                    retentionRate = state.retentionRate,
                    masteredCount = state.masteredCount,
                )

                // 2. Gráfico de Barras Semanal (.ox-chart-bars)
                WeeklyBarChartCard(
                    weeklyBars = state.weeklyBars,
                    totalPeriodReviews = state.totalPeriodReviews,
                    period = state.selectedPeriod,
                )

                // 3. Distribuição do Aprendizado (.ox-chart-hbar)
                LearningDistributionCard(
                    totalCards = state.totalCards,
                    newCount = state.newCount,
                    learningCount = state.learningCount,
                    masteredCount = state.masteredCount,
                    newPercentage = state.newPercentage,
                    learningPercentage = state.learningPercentage,
                    masteredPercentage = state.masteredPercentage,
                )

                Spacer(Modifier.height(16.dp))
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
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(6.dp))

        // Seletor de período no estilo .ox-chips
        val isDark = isSystemInDarkTheme()
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
        ) {
            StatsPeriod.entries.forEach { period ->
                val isSelected = period == selectedPeriod
                val chipBg = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                }
                val chipTextColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                val chipBorder = if (isSelected) {
                    null
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.6f))
                }

                Surface(
                    onClick = { onSelectPeriod(period) },
                    shape = RoundedCornerShape(999.dp),
                    color = chipBg,
                    border = chipBorder,
                    modifier = Modifier.height(34.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = chipTextColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyMetricsGrid(
    reviewedToday: Int,
    streakDays: Int,
    retentionRate: Int,
    masteredCount: Int,
) {
    val isDark = isSystemInDarkTheme()
    val colorNovos = if (isDark) ColorNovosDark else ColorNovosLight
    val colorDominados = if (isDark) ColorDominadosDark else ColorDominadosLight
    val colorStreak = if (isDark) Color(0xFFF97316) else Color(0xFFEA580C)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricCard(
                label = "REVISADOS HOJE",
                value = reviewedToday.toString(),
                caption = "cards estudados",
                icon = Icons.Outlined.CheckCircle,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = "SEQUÊNCIA",
                value = "$streakDays ${if (streakDays == 1) "dia" else "dias"}",
                caption = "dias seguidos",
                icon = Icons.Outlined.Whatshot,
                accentColor = colorStreak,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricCard(
                label = "RETENÇÃO",
                value = "$retentionRate%",
                caption = "taxa de acerto",
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                accentColor = colorNovos,
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = "TOTAL DOMINADOS",
                value = masteredCount.toString(),
                caption = "intervalo ≥ 21d",
                icon = Icons.Outlined.Verified,
                accentColor = colorDominados,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.6f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.05.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor.copy(alpha = 0.95f),
                    modifier = Modifier.size(17.dp),
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Default,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WeeklyBarChartCard(
    weeklyBars: List<DailyBarData>,
    totalPeriodReviews: Int,
    period: StatsPeriod,
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (period == StatsPeriod.THIS_WEEK) "Atividade semanal" else "Atividade do período",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$totalPeriodReviews ${if (totalPeriodReviews == 1) "revisão realizada" else "revisões realizadas"}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Gráfico de 7 colunas (Seg a Dom)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                weeklyBars.forEach { bar ->
                    WeeklyBarColumn(
                        bar = bar,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyBarColumn(
    bar: DailyBarData,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val animatedHeightRatio by animateFloatAsState(
        targetValue = bar.heightRatio,
        animationSpec = tween(durationMillis = 400),
        label = "barHeight",
    )

    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        // Quantidade no topo da coluna
        Text(
            text = if (bar.count > 0) bar.count.toString() else "-",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (bar.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(4.dp))

        // Trilha vertical da barra
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(96.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (animatedHeightRatio > 0f) {
                val barBrush = if (bar.isToday) {
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.5f else 0.45f),
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.3f else 0.25f),
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(animatedHeightRatio)
                        .clip(RoundedCornerShape(6.dp))
                        .background(barBrush),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Rótulo do dia da semana
        Text(
            text = bar.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (bar.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LearningDistributionCard(
    totalCards: Int,
    newCount: Int,
    learningCount: Int,
    masteredCount: Int,
    newPercentage: Int,
    learningPercentage: Int,
    masteredPercentage: Int,
) {
    val isDark = isSystemInDarkTheme()
    val colorNovos = if (isDark) ColorNovosDark else ColorNovosLight
    val colorEmAprendizado = if (isDark) ColorEmAprendizadoDark else ColorEmAprendizadoLight
    val colorDominados = if (isDark) ColorDominadosDark else ColorDominadosLight

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = "Distribuição do aprendizado",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Total de $totalCards ${if (totalCards == 1) "card cadastrado" else "cards cadastrados"}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            // Barra horizontal segmentada (.ox-chart-hbar)
            if (totalCards > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    if (newPercentage > 0) {
                        Box(
                            modifier = Modifier
                                .weight(newPercentage.toFloat())
                                .fillMaxHeight()
                                .background(colorNovos),
                        )
                    }
                    if (learningPercentage > 0) {
                        Box(
                            modifier = Modifier
                                .weight(learningPercentage.toFloat())
                                .fillMaxHeight()
                                .background(colorEmAprendizado),
                        )
                    }
                    if (masteredPercentage > 0) {
                        Box(
                            modifier = Modifier
                                .weight(masteredPercentage.toFloat())
                                .fillMaxHeight()
                                .background(colorDominados),
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
            }

            Spacer(Modifier.height(16.dp))

            // Legenda das categorias
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DistributionLegendItem(
                    color = colorNovos,
                    label = "Novos",
                    count = newCount,
                    percentage = newPercentage,
                )
                DistributionLegendItem(
                    color = colorEmAprendizado,
                    label = "Em aprendizado",
                    count = learningCount,
                    percentage = learningPercentage,
                )
                DistributionLegendItem(
                    color = colorDominados,
                    label = "Dominados",
                    count = masteredCount,
                    percentage = masteredPercentage,
                )
            }

            Spacer(Modifier.height(14.dp))

            // Caixa explicativa pedagógica (SM-2)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(top = 1.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Cartões dominados possuem intervalo consolidado de 21 dias ou mais no algoritmo de repetição espaçada.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(8.dp))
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
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
