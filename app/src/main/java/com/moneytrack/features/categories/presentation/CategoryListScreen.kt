package com.moneytrack.features.categories.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppRadius
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.database.tables.Category
import com.moneytrack.features.categories.domain.CategoryColors
import com.moneytrack.features.categories.domain.CategoryIcons
import com.moneytrack.features.categories.domain.CategoryKind
import com.moneytrack.shared.presentation.EmptyState

/**
 * Daftar kategori: 2 tab (Pengeluaran / Pemasukan), urutan bisa diubah dengan
 * drag & drop lewat gagang ≡ (Tugas 2).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryListScreen(
    workspaceId: String,
    onBack: () -> Unit,
    onNew: (type: String) -> Unit,
    onEdit: (id: String) -> Unit,
    onOpenTags: () -> Unit,
    vm: CategoryViewModel = viewModel()
) {
    var tab by rememberSaveable { mutableStateOf(0) }
    val type = if (tab == 0) CategoryKind.EXPENSE else CategoryKind.INCOME

    // Workspace lama (dari Pertemuan 2) diisi kategori bawaan saat daftar pertama dibuka.
    LaunchedEffect(workspaceId) { vm.ensureSeeded(workspaceId) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Kategori") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    },
                    actions = {
                        IconButton(onClick = onOpenTags) {
                            Icon(Icons.Outlined.Label, contentDescription = "Kelola Tag")
                        }
                    }
                )
                TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Pengeluaran") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Pemasukan") })
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNew(type) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Kategori Baru") }
            )
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            CategoryTab(workspaceId, type, onEdit, vm)
        }
    }
}

@Composable
private fun CategoryTab(workspaceId: String, type: String, onEdit: (String) -> Unit, vm: CategoryViewModel) {
    val flow = remember(workspaceId, type) { vm.watchCategories(workspaceId, type) }
    val categories by flow.collectAsStateWithLifecycle<List<Category>?>(initialValue = null)
    val list = categories
    when {
        list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        list.isEmpty() -> EmptyState(icon = Icons.Outlined.Category, title = "Belum ada kategori")
        else -> ReorderableCategoryList(
            source = list,
            onReorder = { ids -> vm.reorderCategories(ids) },
            onEdit = onEdit
        )
    }
}

/**
 * Daftar yang bisa di-drag. Selama drag, urutan disimpan di state lokal [ordered];
 * saat dilepas, urutan final ditulis ke DB sekali (satu transaksi).
 */
@Composable
private fun ReorderableCategoryList(
    source: List<Category>,
    onReorder: (List<String>) -> Unit,
    onEdit: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val ordered = remember { mutableStateListOf<Category>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    // Sinkron dari DB — kecuali saat user sedang menyeret.
    LaunchedEffect(source) {
        if (draggingId == null) {
            ordered.clear()
            ordered.addAll(source)
        }
    }

    fun swapIfNeeded() {
        val visible = listState.layoutInfo.visibleItemsInfo
        val current = visible.firstOrNull { it.key == draggingId } ?: return
        val from = ordered.indexOfFirst { it.id == draggingId }
        // Layout belum menyusul setelah swap sebelumnya → tunggu, supaya tidak swap ganda.
        if (from < 0 || current.index != from) return
        val center = current.offset + current.size / 2f + dragOffset
        val target = visible.firstOrNull {
            it.key != draggingId && center >= it.offset && center <= it.offset + it.size
        } ?: return
        val to = ordered.indexOfFirst { it.id == target.key }
        if (to < 0) return
        ordered.add(to, ordered.removeAt(from))
        dragOffset -= (target.offset - current.offset)
    }

    fun finishDrag() {
        if (draggingId != null) onReorder(ordered.map { it.id })
        draggingId = null
        dragOffset = 0f
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = AppSpacing.xl, top = AppSpacing.xl, end = AppSpacing.xl, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        items(ordered, key = { it.id }) { category ->
            val dragging = category.id == draggingId
            val rowModifier = if (dragging) {
                Modifier.zIndex(1f).graphicsLayer { translationY = dragOffset; shadowElevation = 12f }
            } else {
                Modifier
            }
            CategoryTile(
                category = category,
                modifier = rowModifier,
                onClick = { onEdit(category.id) },
                handleModifier = Modifier.pointerInput(category.id) {
                    detectDragGestures(
                        onDragStart = { draggingId = category.id; dragOffset = 0f },
                        onDrag = { change, amount ->
                            change.consume()
                            dragOffset += amount.y
                            swapIfNeeded()
                        },
                        onDragEnd = { finishDrag() },
                        onDragCancel = { finishDrag() }
                    )
                }
            )
        }
    }
}

@Composable
private fun CategoryTile(
    category: Category,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val color = CategoryColors.fromValue(category.color)
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outline)
    ) {
        Row(
            // Kategori sistem tidak bisa diedit → tidak bisa diklik.
            Modifier.clickable(enabled = !category.isSystem, onClick = onClick).padding(AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Icon(
                Icons.Filled.DragHandle,
                contentDescription = "Geser untuk mengubah urutan",
                tint = cs.onSurfaceVariant,
                modifier = handleModifier.padding(AppSpacing.xs).size(24.dp)
            )
            Box(
                Modifier.size(40.dp).background(color.copy(alpha = 0.15f), RoundedCornerShape(AppRadius.md)),
                contentAlignment = Alignment.Center
            ) {
                Icon(CategoryIcons.fromName(category.icon), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Text(
                category.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (category.isSystem) {
                Surface(shape = RoundedCornerShape(AppRadius.sm), color = cs.background) {
                    Text(
                        "Sistem",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xs)
                    )
                }
            } else {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
            }
        }
    }
}
