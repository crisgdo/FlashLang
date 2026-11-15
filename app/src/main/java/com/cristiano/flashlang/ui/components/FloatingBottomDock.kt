package com.cristiano.flashlang.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

sealed class DockTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
) {
    data object Decks : DockTab(
        route = "home",
        label = "Baralhos",
        activeIcon = Icons.Filled.Style,
        inactiveIcon = Icons.Outlined.Style,
    )

    data object Prompts : DockTab(
        route = "prompts",
        label = "Prompts",
        activeIcon = Icons.Filled.AutoAwesome,
        inactiveIcon = Icons.Outlined.AutoAwesome,
    )

    data object Backup : DockTab(
        route = "backup",
        label = "Backup",
        activeIcon = Icons.Filled.Backup,
        inactiveIcon = Icons.Outlined.Backup,
    )

    companion object {
        val items = listOf(Decks, Prompts, Backup)
    }
}

@Composable
fun FloatingBottomDock(
    currentRoute: String,
    onNavigateToTab: (String) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    glassmorphismEnabled: Boolean = false,
) {
    val isDark = isSystemInDarkTheme()

    val containerColor = if (isDark) {
        Color(0xF2141416) // ~95% opacidade
    } else {
        Color(0xF5FFFFFF) // ~96% opacidade
    }

    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (isDark) 0.35f else 0.55f,
    )

    val isBlurActive = glassmorphismEnabled && hazeState != null

    val baseModifier = modifier
        .fillMaxWidth()
        .height(70.dp)
        .shadow(
            elevation = 12.dp,
            shape = RoundedCornerShape(36.dp),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.5f else 0.15f),
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.3f else 0.1f),
        )
        .clip(RoundedCornerShape(36.dp))

    val dockModifier = if (glassmorphismEnabled && hazeState != null) {
        baseModifier.hazeChild(
            state = hazeState,
            style = HazeDefaults.style(
                backgroundColor = if (isDark) Color(0x99141416) else Color(0xB3FFFFFF),
                blurRadius = 24.dp,
                noiseFactor = 0.05f,
            ),
        )
    } else {
        baseModifier
    }

    Surface(
        modifier = dockModifier,
        shape = RoundedCornerShape(36.dp),
        color = if (isBlurActive) Color.Transparent else containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockTab.items.forEach { tab ->
                val isSelected = currentRoute == tab.route

                val activeTint = MaterialTheme.colorScheme.onSurface
                val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

                val pillBgColor = if (isDark) {
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
                }

                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onNavigateToTab(tab.route) },
                        )
                        .semantics {
                            role = Role.Tab
                            contentDescription = tab.label
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(58.dp)
                                .height(32.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isSelected) pillBgColor else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = null,
                                tint = if (isSelected) activeTint else inactiveTint,
                                modifier = Modifier.size(23.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                letterSpacing = 0.1.sp,
                            ),
                            color = if (isSelected) activeTint else inactiveTint,
                        )
                    }
                }
            }
        }
    }
}
