package com.cristiano.flashlang.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristiano.flashlang.data.model.DeckListItem
import com.cristiano.flashlang.ui.settings.SettingsDialog
import com.cristiano.flashlang.ui.theme.ArchivoFontFamily
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.cristiano.flashlang.ui.theme.BadgeAmberBackgroundDark
import com.cristiano.flashlang.ui.theme.BadgeAmberBackgroundLight
import com.cristiano.flashlang.ui.theme.BadgeAmberTextDark
import com.cristiano.flashlang.ui.theme.BadgeAmberTextLight
import com.cristiano.flashlang.ui.theme.BadgeGreenBackgroundDark
import com.cristiano.flashlang.ui.theme.BadgeGreenBackgroundLight
import com.cristiano.flashlang.ui.theme.BadgeGreenTextDark
import com.cristiano.flashlang.ui.theme.BadgeGreenTextLight
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onImportClick: () -> Unit,
    onPromptsClick: () -> Unit = {},
    onBackupClick: () -> Unit = {},
    onDeckClick: (Long) -> Unit,
    onManageClick: (Long) -> Unit,
    onExportClick: (Long) -> Unit,
    onStatsClick: () -> Unit = {},
    hazeState: HazeState? = null,
    isGlassmorphismEnabled: Boolean = false,
    onToggleGlassmorphism: ((Boolean) -> Unit)? = null,
) {
    val decks by viewModel.decks.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    var deckIdToDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    var deckIdToCategorize by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCategoryManager by rememberSaveable { mutableStateOf(false) }
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var categoryToRename by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryToDelete by rememberSaveable { mutableStateOf<String?>(null) }
    var topMenuExpanded by remember { mutableStateOf(false) }

    val collapsedSections = rememberSaveable(saver = listSaver(
        save = { it.toList() },
        restore = { mutableStateListOf<String>().apply { addAll(it) } }
    )) { mutableStateListOf<String>() }

    val context = LocalContext.current
    val filterPreferences = remember(context) {
        context.getSharedPreferences("flashlang_home_preferences", android.content.Context.MODE_PRIVATE)
    }

    val categoryNames = categories.mapNotNull { it.category?.trim()?.takeIf(String::isNotEmpty) }
        .distinctBy { it.lowercase(Locale.ROOT) }
        .sortedBy { it.lowercase(Locale.ROOT) }
    val hasUncategorized = categories.any { it.category.isNullOrBlank() }

    val categoryTabs = remember(categoryNames, hasUncategorized) {
        buildList {
            add(CategoryTab.All)
            categoryNames.forEach { name ->
                add(CategoryTab.Named(name))
            }
            if (hasUncategorized) {
                add(CategoryTab.Uncategorized)
            }
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val chipListState = rememberLazyListState()

    val initialTabKey = remember {
        filterPreferences.getString("deck_category_filter", "__all__") ?: "__all__"
    }
    val initialPageIndex = remember(categoryTabs) {
        categoryTabs.indexOfFirst { it.key == initialTabKey }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPageIndex,
        pageCount = { categoryTabs.size },
    )

    var hasRestoredSavedPage by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(categoryTabs) {
        if (!hasRestoredSavedPage && categoryTabs.size > 1) {
            val targetIndex = categoryTabs.indexOfFirst { it.key == initialTabKey }
            if (targetIndex > 0 && targetIndex < categoryTabs.size) {
                pagerState.scrollToPage(targetIndex)
            }
            hasRestoredSavedPage = true
        }
    }

    LaunchedEffect(pagerState.currentPage, categoryTabs) {
        if (categoryTabs.isNotEmpty()) {
            val safeIndex = pagerState.currentPage.coerceIn(0, categoryTabs.lastIndex)
            val tab = categoryTabs[safeIndex]
            filterPreferences.edit().putString("deck_category_filter", tab.key).apply()
            chipListState.animateScrollToItem(safeIndex)
        }
    }

    val sections = decks.groupBy {
        it.deck.category?.trim()?.takeIf(String::isNotEmpty)?.lowercase(Locale.ROOT) ?: "__none__"
    }.map { (key, items) ->
        val name = if (key == "__none__") "Sem categoria" else items.first().deck.category!!.trim()
        DeckCategorySection(name, items.sortedBy { it.deck.name.lowercase(Locale.ROOT) })
    }.sortedWith(compareBy<DeckCategorySection> { it.category == "Sem categoria" }.thenBy { it.category.lowercase(Locale.ROOT) })

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Meus baralhos",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = ArchivoFontFamily,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    IconButton(onClick = { topMenuExpanded = true }) {
                        Icon(
                            Icons.Outlined.MoreVert,
                            contentDescription = "Mais opções",
                            tint = if (topMenuExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    DropdownMenu(
                        expanded = topMenuExpanded,
                        onDismissRequest = { topMenuExpanded = false },
                        modifier = Modifier.width(220.dp),
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 8.dp,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Gerenciar categorias",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Category,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                topMenuExpanded = false
                                showCategoryManager = true
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Configurações",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Settings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                topMenuExpanded = false
                                showSettingsDialog = true
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onImportClick,
                modifier = Modifier.padding(bottom = 96.dp),
                shape = RoundedCornerShape(999.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Importar", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            )
        },
    ) { padding ->
        if (decks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Nenhum baralho ainda. Importe o primeiro!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // Chips de Filtro fixos no topo
                LazyRow(
                    state = chipListState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categoryTabs.size, key = { categoryTabs[it].key }) { index ->
                        val tab = categoryTabs[index]
                        CategoryFilterChip(
                            label = tab.label,
                            isSelected = pagerState.currentPage == index,
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                        )
                    }
                }

                // HorizontalPager para deslizar entre categorias
                val pagerModifier = if (isGlassmorphismEnabled && hazeState != null) {
                    Modifier
                        .fillMaxSize()
                        .hazeSource(state = hazeState)
                } else {
                    Modifier.fillMaxSize()
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = pagerModifier,
                ) { page ->
                    val tab = categoryTabs.getOrNull(page) ?: CategoryTab.All
                    val pageDecks = when (tab) {
                        CategoryTab.All -> decks
                        is CategoryTab.Named -> decks.filter { it.deck.category?.trim()?.equals(tab.name, ignoreCase = true) == true }
                        CategoryTab.Uncategorized -> decks.filter { it.deck.category.isNullOrBlank() }
                    }
                    val totalPending = pageDecks.sumOf { it.pendingCount }
                    val activeDecksCount = pageDecks.count { it.cardCount > 0 }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 8.dp,
                            end = 16.dp,
                            bottom = 190.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Hero Banner
                        item {
                            HeroBanner(
                                totalPending = totalPending,
                                totalDecks = activeDecksCount,
                                onClick = onStatsClick,
                            )
                        }

                        if (pageDecks.isEmpty()) {
                            item {
                                Text(
                                    text = "Nenhum baralho nesta categoria.",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else if (tab is CategoryTab.All) {
                            sections.forEach { section ->
                                val isCollapsed = collapsedSections.contains(section.category)
                                val sectionPending = section.decks.sumOf { it.pendingCount }

                                item(key = "section-${section.category.lowercase(Locale.ROOT)}") {
                                    SectionHeader(
                                        category = section.category,
                                        deckCount = section.decks.size,
                                        pendingCount = sectionPending,
                                        isCollapsed = isCollapsed,
                                        onToggleCollapse = {
                                            if (isCollapsed) collapsedSections.remove(section.category)
                                            else collapsedSections.add(section.category)
                                        },
                                    )
                                }

                                if (!isCollapsed) {
                                    items(section.decks, key = { "deck-${it.deck.id}" }) { item ->
                                        HomeDeckRow(
                                            item = item,
                                            onDelete = { deckIdToDelete = item.deck.id },
                                            onClick = { onDeckClick(item.deck.id) },
                                            onExport = { onExportClick(item.deck.id) },
                                            onManage = { onManageClick(item.deck.id) },
                                            onCategory = { deckIdToCategorize = item.deck.id },
                                        )
                                    }
                                }
                            }
                        } else {
                            items(pageDecks.sortedBy { it.deck.name.lowercase(Locale.ROOT) }, key = { "deck-${it.deck.id}" }) { item ->
                                HomeDeckRow(
                                    item = item,
                                    onDelete = { deckIdToDelete = item.deck.id },
                                    onClick = { onDeckClick(item.deck.id) },
                                    onExport = { onExportClick(item.deck.id) },
                                    onManage = { onManageClick(item.deck.id) },
                                    onCategory = { deckIdToCategorize = item.deck.id },
                                )
                            }
                        }
                    }
                }
            }

                // Gradiente de desvanecimento na base (scrim fade) atrás da barra flutuante quando glassmorphism está desativado
                if (!isGlassmorphismEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.75f),
                                        MaterialTheme.colorScheme.background,
                                    ),
                                ),
                            ),
                    )
                }
            }
        }
    }

    deckIdToDelete?.let { deckId ->
        val item = decks.firstOrNull { it.deck.id == deckId }
        if (item != null) {
            DeleteDeckConfirmationDialog(
                deckName = item.deck.name,
                cardCount = item.cardCount,
                onConfirm = {
                    viewModel.deleteDeck(deckId)
                    deckIdToDelete = null
                },
                onDismiss = { deckIdToDelete = null },
            )
        }
    }

    deckIdToCategorize?.let { deckId ->
        val item = decks.firstOrNull { it.deck.id == deckId }
        if (item != null) {
            DeckCategoryBottomSheet(
                deckId = deckId,
                currentCategory = item.deck.category,
                categories = categoryNames,
                onDismiss = { deckIdToCategorize = null },
                onSave = { category ->
                    viewModel.setDeckCategory(deckId, category)
                    deckIdToCategorize = null
                },
            )
        }
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            categories = categories,
            onDismiss = { showCategoryManager = false },
            onRename = { category ->
                categoryToRename = category
            },
            onDelete = { category ->
                categoryToDelete = category
            },
        )
    }

    categoryToRename?.let { currentName ->
        RenameCategoryDialog(
            currentName = currentName,
            onDismiss = { categoryToRename = null },
            onSave = { newName ->
                viewModel.renameCategory(currentName, newName)
                categoryToRename = null
            },
        )
    }

    categoryToDelete?.let { categoryName ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Excluir categoria?") },
            text = { Text("Os baralhos da categoria \"$categoryName\" ficarão sem categoria.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeCategory(categoryName)
                    categoryToDelete = null
                }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { categoryToDelete = null }) { Text("Cancelar") } },
        )
    }

    if (showSettingsDialog && onToggleGlassmorphism != null) {
        SettingsDialog(
            isGlassmorphismEnabled = isGlassmorphismEnabled,
            onToggleGlassmorphism = onToggleGlassmorphism,
            onDismiss = { showSettingsDialog = false },
        )
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val containerColor = if (isSelected) {
        if (isDark) Color(0xFFFAF7F6) else Color(0xFF191817)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val contentColor = if (isSelected) {
        if (isDark) Color(0xFF0B0B0C) else Color.White
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.5f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun HeroBanner(
    totalPending: Int,
    totalDecks: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()

    val baseColor = if (isDark) Color(0xFF242327) else Color(0xFFFFF7ED)
    val borderColor = if (isDark) Color(0x59FF7A00) else Color(0xFFFED7AA)
    val tagColor = if (isDark) Color(0xFFFF7A00) else Color(0xFFC84800)
    val countColor = if (isDark) Color(0xFFFAF7F6) else Color(0xFF191817)
    val subtitleColor = if (isDark) Color(0xFFB1ADAB) else Color(0xFF57534E)

    val glowGradient = Brush.radialGradient(
        colors = if (isDark) {
            listOf(Color(0x33FF7A00), Color.Transparent)
        } else {
            listOf(Color(0x1AFF7A00), Color.Transparent)
        },
        center = Offset(Float.POSITIVE_INFINITY, 0f),
        radius = 480f,
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = baseColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(glowGradient)
                .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = "PARA REVISAR HOJE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = tagColor,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$totalPending cards",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = ArchivoFontFamily,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 38.sp,
                        ),
                        color = countColor,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (totalPending == 0 && totalDecks > 0) "Tudo em dia!" else "em $totalDecks ${if (totalDecks == 1) "baralho" else "baralhos"}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = subtitleColor,
                    )
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "Ver estatísticas",
                        tint = subtitleColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    category: String,
    deckCount: Int,
    pendingCount: Int,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleCollapse)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = category,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = ArchivoFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "$deckCount ${if (deckCount == 1) "baralho" else "baralhos"} · $pendingCount hoje",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (isCollapsed) "Expandir $category" else "Recolher $category",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (isCollapsed) -90f else 0f),
            )
        }
    }
}

@Composable
private fun HomeDeckRow(
    item: DeckListItem,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    onExport: () -> Unit,
    onManage: () -> Unit,
    onCategory: () -> Unit,
) {
    var menuExpanded by remember(item.deck.id) { mutableStateOf(false) }
    val isDark = isSystemInDarkTheme()

    val amberBg = if (isDark) BadgeAmberBackgroundDark else BadgeAmberBackgroundLight
    val amberText = if (isDark) BadgeAmberTextDark else BadgeAmberTextLight
    val greenBg = if (isDark) BadgeGreenBackgroundDark else BadgeGreenBackgroundLight
    val greenText = if (isDark) BadgeGreenTextDark else BadgeGreenTextLight

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (menuExpanded) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
        },
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Estudar ${item.deck.name}"
                role = Role.Button
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = item.deck.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${languageName(item.deck.language)} · ${item.cardCount} cards",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }

            Surface(
                shape = CircleShape,
                color = if (item.pendingCount > 0) amberBg else greenBg,
            ) {
                Text(
                    text = if (item.pendingCount > 0) "${item.pendingCount} hoje" else "Em dia",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (item.pendingCount > 0) amberText else greenText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    maxLines = 1,
                    softWrap = false,
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        Icons.Outlined.MoreVert,
                        contentDescription = "Mais opções",
                        tint = if (menuExpanded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.width(200.dp),
                    shape = RoundedCornerShape(14.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 8.dp,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Gerenciar",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.List,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onManage()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Exportar",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Upload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onExport()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Categoria",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.LocalOffer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onCategory()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Excluir",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

private sealed interface CategoryTab {
    val key: String
    val label: String

    data object All : CategoryTab {
        override val key = "__all__"
        override val label = "Todas"
    }

    data class Named(val name: String) : CategoryTab {
        override val key = "category:${name.lowercase(Locale.ROOT)}"
        override val label = name
    }

    data object Uncategorized : CategoryTab {
        override val key = "__none__"
        override val label = "Sem categoria"
    }
}

private data class DeckCategorySection(val category: String, val decks: List<DeckListItem>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeckCategoryBottomSheet(
    deckId: Long,
    currentCategory: String?,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    var selectedCategory by rememberSaveable(deckId) { mutableStateOf(currentCategory) }
    var isAddingNewCategory by rememberSaveable(deckId) { mutableStateOf(false) }
    var newCategoryText by rememberSaveable(deckId) { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 14.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .background(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(9.dp),
                    )
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "Categoria do baralho",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
            ) {
                categories.forEach { category ->
                    val isSelected = !isAddingNewCategory && selectedCategory.equals(category, ignoreCase = true)
                    CategorySheetItem(
                        label = category,
                        selected = isSelected,
                        onClick = {
                            isAddingNewCategory = false
                            selectedCategory = category
                        },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        thickness = 1.dp,
                    )
                }

                val isUncategorizedSelected = !isAddingNewCategory && selectedCategory.isNullOrBlank()
                CategorySheetItem(
                    label = "Sem categoria",
                    selected = isUncategorizedSelected,
                    onClick = {
                        isAddingNewCategory = false
                        selectedCategory = null
                    },
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    thickness = 1.dp,
                )

                if (!isAddingNewCategory) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isAddingNewCategory = true
                            }
                            .padding(vertical = 14.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Nova categoria",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newCategoryText,
                            onValueChange = { newCategoryText = it },
                            placeholder = { Text("Nome da nova categoria", fontSize = 14.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = {
                                    isAddingNewCategory = false
                                    newCategoryText = ""
                                }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Cancelar nova categoria",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    val finalCategory = if (isAddingNewCategory) {
                        newCategoryText.trim().takeIf(String::isNotEmpty)
                    } else {
                        selectedCategory
                    }
                    onSave(finalCategory)
                },
                enabled = !isAddingNewCategory || newCategoryText.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = "Salvar",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun CategorySheetItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CustomSheetRadioButton(selected = selected)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun CustomSheetRadioButton(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .border(
                width = 2.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                    )
            )
        }
    }
}

@Composable
private fun DeleteDeckConfirmationDialog(
    deckName: String,
    cardCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x9E05060C))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 16.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text(
                        text = "Excluir baralho?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val cardsLabel = if (cardCount == 1) "1 card será removido" else "$cardCount cards serão removidos"
                    Text(
                        text = "\"$deckName\" e seus $cardsLabel. Essa ação não pode ser desfeita.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "Cancelar",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        val dangerRed = Color(0xFFFF5467)
                        val dangerRedBg = Color(0x26FF5467)
                        Button(
                            onClick = onConfirm,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = dangerRedBg,
                                contentColor = dangerRed,
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "Excluir",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryManagerDialog(
    categories: List<com.cristiano.flashlang.data.model.DeckCategoryCount>,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val containerColor = if (isDark) Color(0xFF201F22) else Color.White
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.55f)
    val validCategories = remember(categories) {
        categories.filter { !it.category.isNullOrBlank() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Gerenciar categorias",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ArchivoFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (validCategories.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Nenhuma categoria criada ainda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        validCategories.forEach { categoryCount ->
                            val category = categoryCount.category.orEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    val countText = "${categoryCount.deckCount} ${if (categoryCount.deckCount == 1) "baralho" else "baralhos"}"
                                    Text(
                                        text = countText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Normal,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                IconButton(
                                    onClick = { onRename(category) },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Renomear $category",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(category) },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Excluir $category",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(
                        text = "Concluído",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun RenameCategoryDialog(currentName: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var newName by rememberSaveable(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renomear categoria") },
        text = {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Nome") },
                singleLine = true,
            )
        },
        confirmButton = { TextButton(onClick = { if (newName.isNotBlank()) onSave(newName) }, enabled = newName.isNotBlank()) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

private fun languageName(language: String): String = when (language) {
    "en" -> "Inglês"
    "es" -> "Espanhol"
    else -> language
}
