package org.example.ui.cells

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.ui.components.CellNaming
import org.example.ui.components.CellState
import org.example.ui.components.CircleIconButton
import org.example.ui.components.FACTORY_NAME
import org.example.ui.components.FixChip
import org.example.ui.components.FixIcons
import org.example.ui.components.FixInput
import org.example.ui.components.MetaRow
import org.example.ui.components.Pill
import org.example.ui.components.StateMessage
import org.example.ui.components.cellState
import org.example.ui.theme.Fix
import org.example.ui.theme.FixColors
import org.example.ui.theme.FixType

/** Сетка ячеек корпуса (макет «2 · Ячейки»). */
@Composable
fun CellsScreen(
    onCellClick: (String, Int) -> Unit = { _, _ -> },
    viewModel: CellsViewModel = viewModel(factory = CellsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = Fix.colors

    val groups = remember(state.cells) { CellNaming.groups(state.cells) }
    val labels = remember(state.cells) { CellNaming.labels(state.cells) }
    val groupIndex = state.selectedGroup.coerceIn(0, (groups.size - 1).coerceAtLeast(0))
    val (groupTitle, groupCells) = groups.getOrNull(groupIndex) ?: ("Корпус 1" to emptyList())
    val visibleCells = groupCells.filter { cell ->
        state.searchQuery.isBlank() ||
            labels[cell.id]?.code?.contains(state.searchQuery.trim(), ignoreCase = true) == true ||
            cell.number.toString() == state.searchQuery.trim()
    }
    val states = visibleCells.associate { it.id to cellState(it, state.activeIncidents) }
    val checked = groupCells.count { cellState(it, state.activeIncidents) != CellState.Unchecked }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Заголовок
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(groupTitle, style = FixType.title, color = c.text)
                MetaRow(
                    parts = listOf(FACTORY_NAME, "${groupCells.size} ${cellsWord(groupCells.size)}"),
                    style = FixType.body,
                )
            }
            CircleIconButton(FixIcons.Search, contentDescription = "Поиск", onClick = viewModel::toggleSearch)
        }

        if (state.isSearchOpen) {
            FixInput(
                label = "Поиск ячейки",
                value = state.searchQuery,
                onValueChange = viewModel::setSearchQuery,
                placeholder = "Например, A-6",
            )
        }

        // Корпуса
        if (groups.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                groups.forEachIndexed { index, (title, _) ->
                    FixChip(title, selected = index == groupIndex, onClick = { viewModel.selectGroup(index) })
                }
            }
        }

        when {
            state.isLoading && state.cells.isEmpty() -> StateMessage("Загрузка ячеек…", loading = true)

            state.error != null && state.cells.isEmpty() -> StateMessage(
                text = state.error!!,
                isError = true,
                actionText = "Повторить",
                onAction = viewModel::load,
            )

            visibleCells.isEmpty() -> StateMessage("Ячейки не найдены")

            else -> {
                // Сетка 4 колонки, отступ 8
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleCells.chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { cell ->
                                CellTile(
                                    code = labels[cell.id]?.code ?: "№${cell.number}",
                                    state = states.getValue(cell.id),
                                    onClick = { onCellClick(cell.id, cell.number) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }

                ProgressCard(checked = checked, total = groupCells.size)
            }
        }
    }
}

@Composable
private fun CellTile(code: String, state: CellState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Fix.colors
    val (bg, fg) = state.colors(c)
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .height(68.dp)
            .clip(shape)
            .background(bg)
            .then(if (state == CellState.Incident) Modifier.border(1.5.dp, c.danger, shape) else Modifier)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(code, style = FixType.subtitle, color = c.text, maxLines = 1)
        Text(state.label, style = FixType.caption, color = fg, maxLines = 1)
    }
}

private fun CellState.colors(c: FixColors) = when (this) {
    CellState.Ok -> c.successContainer to c.success
    CellState.Warning -> c.warningContainer to c.warning
    CellState.Incident -> c.dangerContainer to c.danger
    CellState.Unchecked -> c.surfaceMuted to c.textTertiary
}

@Composable
private fun ProgressCard(checked: Int, total: Int) {
    val c = Fix.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceMuted)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Проверено $checked из $total", style = FixType.bodyMedium, color = c.text)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(Pill)
                .background(c.border),
        ) {
            val fraction = if (total == 0) 0f else checked.toFloat() / total
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(c.primary),
            )
        }
    }
}

private fun cellsWord(n: Int): String {
    val mod100 = n % 100
    val mod10 = n % 10
    return when {
        mod100 in 11..14 -> "ячеек"
        mod10 == 1 -> "ячейка"
        mod10 in 2..4 -> "ячейки"
        else -> "ячеек"
    }
}
