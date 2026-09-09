package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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

    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.library_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
        )
        OutlinedTextField(
            value = q,
            onValueChange = { q = it; vm.setQuery(it) },
            label = { Text(stringResource(R.string.search_exercise)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            item {
                FilterChip(selected = zonaSel == null, onClick = { zonaSel = null; vm.setZona(null) }, label = { Text(stringResource(R.string.filter_all)) })
            }
            items(zonas) { z ->
                FilterChip(selected = zonaSel == z, onClick = {
                    zonaSel = if (zonaSel == z) null else z
                    vm.setZona(zonaSel)
                }, label = { Text(z) })
            }
        }
        Spacer(Modifier.height(4.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            item {
                FilterChip(selected = nivelSel == null, onClick = { nivelSel = null; vm.setNivel(null) }, label = { Text(stringResource(R.string.filter_all_levels)) })
            }
            items(listOf(1, 2, 3)) { n ->
                FilterChip(
                    selected = nivelSel == n,
                    onClick = { nivelSel = if (nivelSel == n) null else n; vm.setNivel(nivelSel) },
                    label = { Text(stringResource(R.string.level_n, n)) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // Portrait: 1 columna. Landscape: 2 columnas (rúbrica: pantallas horizontales).
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cols = if (maxWidth > maxHeight) 2 else 1
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                items(list) { e ->
                    Card(onClick = { onOpen(e.id) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ZoneArt(e.zonaCuerpo, modifier = Modifier.size(64.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(e.nombre, style = MaterialTheme.typography.titleMedium)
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
}
