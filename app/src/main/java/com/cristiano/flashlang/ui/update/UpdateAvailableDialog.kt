package com.cristiano.flashlang.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cristiano.flashlang.data.update.formatFileSizeMb
import com.cristiano.flashlang.ui.components.OnyxDialog
import com.cristiano.flashlang.ui.components.OnyxDialogBodySection
import com.cristiano.flashlang.ui.components.OnyxDialogCancelFooterRow
import com.cristiano.flashlang.ui.components.OnyxDialogDivider
import com.cristiano.flashlang.ui.components.OnyxHairlinePillButton
import com.cristiano.flashlang.ui.components.OnyxNeutralTextPillButton
import com.cristiano.flashlang.ui.components.OnyxPrimaryPillButton
import com.cristiano.flashlang.ui.theme.onyxColors
import kotlin.math.roundToInt

@Composable
fun UpdateAvailableDialog(
    state: UpdateDialogState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenPermissions: () -> Unit,
    onInstallNow: () -> Unit,
    onOpenInGitHub: () -> Unit,
    onIgnoreVersion: () -> Unit,
    onDismiss: () -> Unit,
) {
    val release = state.release
    val hasApk = !release.apkDownloadUrl.isNullOrBlank()
    val subtitle = buildString {
        append("Versão v${release.version}")
        if (release.apkSizeBytes > 0L) {
            append(" · ")
            append(formatFileSizeMb(release.apkSizeBytes))
        }
    }

    val title = when (state) {
        is UpdateDialogState.Available -> "Nova atualização disponível"
        is UpdateDialogState.Downloading -> "Baixando atualização"
        is UpdateDialogState.PermissionRequired -> "Permissão necessária"
        is UpdateDialogState.ReadyToInstall -> "Pronto para instalar"
        is UpdateDialogState.Error -> "Falha na atualização"
    }

    OnyxDialog(
        title = title,
        subtitle = subtitle,
        onDismissRequest = onDismiss,
        scrollable = false,
    ) {
        when (state) {
            is UpdateDialogState.Available -> {
                val notes = release.releaseNotes.ifBlank {
                    "Melhorias gerais de estabilidade e desempenho."
                }
                OnyxDialogDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "NOVIDADES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OnyxDialogDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hasApk) {
                        OnyxPrimaryPillButton(
                            text = "Baixar e instalar",
                            onClick = onStartDownload,
                            icon = Icons.Outlined.Download,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OnyxPrimaryPillButton(
                            text = "Abrir no GitHub",
                            onClick = onOpenInGitHub,
                            icon = Icons.Outlined.OpenInBrowser,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OnyxNeutralTextPillButton(
                        text = "Depois",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OnyxDialogCancelFooterRow(
                    text = "Ignorar esta versão",
                    onClick = onIgnoreVersion,
                )
            }

            is UpdateDialogState.Downloading -> {
                val onyx = MaterialTheme.onyxColors
                OnyxDialogDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val percentText = state.progress?.let { "${(it * 100f).roundToInt()}%" } ?: "..."
                    val sizeText = if (state.totalBytes > 0L) {
                        "${formatFileSizeMb(state.downloadedBytes)} / ${formatFileSizeMb(state.totalBytes)}"
                    } else {
                        formatFileSizeMb(state.downloadedBytes)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = percentText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = sizeText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (state.progress != null) {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = onyx.subtleRule,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
                    } else {
                        LinearProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = onyx.subtleRule,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
                    }
                }
                OnyxDialogCancelFooterRow(
                    text = "Cancelar",
                    onClick = onCancelDownload,
                )
            }

            is UpdateDialogState.PermissionRequired -> {
                OnyxDialogBodySection(
                    text = "O APK já foi baixado. Para concluir a instalação, permita que o FlashLang instale aplicativos desconhecidos nas configurações do Android e volte para cá.",
                )
                OnyxDialogDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OnyxPrimaryPillButton(
                        text = "Abrir permissões",
                        onClick = onOpenPermissions,
                        icon = Icons.Outlined.Security,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OnyxNeutralTextPillButton(
                        text = "Depois",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            is UpdateDialogState.ReadyToInstall -> {
                OnyxDialogBodySection(
                    text = "O arquivo da versão v${release.version} está pronto no aparelho. Seus baralhos e progresso de estudo serão preservados durante a atualização.",
                )
                OnyxDialogDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OnyxPrimaryPillButton(
                        text = "Instalar agora",
                        onClick = onInstallNow,
                        icon = Icons.Outlined.Download,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OnyxNeutralTextPillButton(
                        text = "Depois",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            is UpdateDialogState.Error -> {
                OnyxDialogBodySection(text = state.message)
                OnyxDialogDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OnyxPrimaryPillButton(
                        text = "Tentar novamente",
                        onClick = onStartDownload,
                        icon = Icons.Outlined.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OnyxHairlinePillButton(
                        text = "Abrir no GitHub",
                        onClick = onOpenInGitHub,
                        icon = Icons.Outlined.OpenInBrowser,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OnyxDialogCancelFooterRow(
                    text = "Fechar",
                    onClick = onDismiss,
                )
            }
        }
    }
}
