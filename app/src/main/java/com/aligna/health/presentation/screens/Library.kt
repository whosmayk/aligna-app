package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.components.LevelChip
import com.aligna.health.presentation.components.ModeBadge
import com.aligna.health.presentation.components.ZoneArt
import com.aligna.health.presentation.vm.LibraryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onOpen: (String) -> Unit, vm: LibraryViewModel = hiltViewModel()) {
    val list by vm.ejercicios.collectAsState()
    val zonas by vm.zonas.collectAsState()
    var zonaSel by remember { mutableStateOf<String?>(null) }
    var nivelSel by remember { mutableStateOf<Int?>(null) }
    var q by remember { mutableStateOf("") }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val cols = if (landscape) 2 else 1
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            // Cabecera scrolleable: ocupa todo el ancho en ambas orientaciones.
            item(span = { GridItemSpan(cols) }) {
                Text(
                    stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            item(span = { GridItemSpan(cols) }) {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it; vm.setQuery(it) },
                    label = { Text(stringResource(R.string.search_exercise)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            }
            item(span = { GridItemSpan(cols) }) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = zonaSel == null,
                            onClick = { zonaSel = null; vm.setZona(null) },
                            label = { Text(stringResource(R.string.filter_all)) }
                        )
                        zonas.forEach { z ->
                            FilterChip(
                                selected = zonaSel == z,
                                onClick = {
                                    zonaSel = if (zonaSel == z) null else z
                                    vm.setZona(zonaSel)
                                },
                                label = { Text(z) }
                            )
                        }
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = nivelSel == null,
                            onClick = { nivelSel = null; vm.setNivel(null) },
                            label = { Text(stringResource(R.string.filter_all_levels)) }
                        )
                        listOf(1, 2, 3).forEach { n ->
                            FilterChip(
                                selected = nivelSel == n,
                                onClick = { nivelSel = if (nivelSel == n) null else n; vm.setNivel(nivelSel) },
                                label = { Text(stringResource(R.string.level_n, n)) }
                            )
                        }
                    }
                }
            }
            items(list) { e ->
                Card(onClick = { onOpen(e.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        ZoneArt(e.zonaCuerpo, modifier = Modifier.size(72.dp), big = true)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.nombre, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ModeBadge(e.modo)
                                LevelChip(e.nivel)
                            }
                            Text(
                                e.zonaCuerpo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
