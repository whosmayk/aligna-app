package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.domain.model.Modo
import com.aligna.health.presentation.components.ListRow
import com.aligna.health.presentation.components.NeonBadge
import com.aligna.health.presentation.components.ScreenHeader
import com.aligna.health.presentation.components.SegmentedControl
import com.aligna.health.presentation.components.ZoneArt
import com.aligna.health.presentation.components.alignaFieldColors
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.LibraryViewModel

@Composable
fun LibraryScreen(onOpen: (String) -> Unit, vm: LibraryViewModel = hiltViewModel()) {
    val list by vm.ejercicios.collectAsState()
    val zonas by vm.zonas.collectAsState()
    var zonaSel by remember { mutableStateOf<String?>(null) }
    var nivelSel by remember { mutableStateOf<Int?>(null) }
    var q by remember { mutableStateOf("") }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = this.maxWidth > this.maxHeight
        val cols = if (landscape) 2 else 1
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp)
        ) {
            // Cabecera scrolleable: ocupa todo el ancho en ambas orientaciones.
            item(span = { GridItemSpan(cols) }) {
                ScreenHeader(title = stringResource(R.string.library_title))
            }
            item(span = { GridItemSpan(cols) }) {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it; vm.setQuery(it) },
                    label = { Text(stringResource(R.string.search_exercise)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = alignaFieldColors()
                )
            }
            item(span = { GridItemSpan(cols) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegmentedControl(
                        options = listOf(stringResource(R.string.filter_all)) + zonas,
                        selected = setOf(if (zonaSel == null) 0 else zonas.indexOf(zonaSel) + 1),
                        onToggle = { i ->
                            zonaSel = if (i == 0 || zonas.getOrNull(i - 1) == zonaSel) null else zonas[i - 1]
                            vm.setZona(zonaSel)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    SegmentedControl(
                        options = listOf(stringResource(R.string.filter_all_levels)) +
                            listOf(1, 2, 3).map { stringResource(R.string.level_n, it) },
                        selected = setOf(if (nivelSel == null) 0 else nivelSel!!),
                        onToggle = { i ->
                            nivelSel = if (i == 0 || nivelSel == i) null else i
                            vm.setNivel(nivelSel)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            items(list, key = { it.id }) { e ->
                ListRow(
                    title = e.nombre,
                    subtitle = stringResource(R.string.level_n, e.nivel) + " · " + e.zonaCuerpo,
                    onClick = { onOpen(e.id) },
                    leading = { ZoneArt(e.zonaCuerpo, modifier = Modifier.size(52.dp)) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NeonBadge(
                                stringResource(
                                    if (e.modo == Modo.REHABILITACION) R.string.mode_short_rehab
                                    else R.string.mode_short_training
                                )
                            )
                            Icon(
                                Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = alignaTokens.neon,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}
