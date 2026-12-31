package com.tpv.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tpv.app.TpvViewModel
import com.tpv.app.data.Categoria
import com.tpv.app.data.Mesa

private val ICONOS = listOf(
    "🍽️", "🥤", "🍺", "☕", "🍕", "🥪", "🍰", "🍦",
    "🥗", "🍖", "🐟", "🍷", "🧴", "🧻", "🧼", "📦",
    "🛒", "🎁", "🖥️", "🔧", "👕", "👟", "📚", "🐾"
)

private val ZONAS = listOf("Salón", "Terraza", "Barra", "Reservado", "Para llevar")

/* ==================== Categorías ==================== */

@Composable
fun CategoriasScreen(vm: TpvViewModel) {
    var editando by remember { mutableStateOf<Categoria?>(null) }
    var mostrar by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Text("Categorías", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("Agrupan los artículos y aparecen como pestañas en la venta.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))

            if (vm.categorias.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Sin categorías.\nCrea la primera con el botón +",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            } else {
                LazyColumn {
                    items(vm.categorias, key = { it.id }) { c ->
                        val n = vm.productos.count { it.categoriaId == c.id }
                        ListItem(
                            leadingContent = { Text(c.icono, fontSize = 22.sp) },
                            headlineContent = { Text(c.nombre, fontWeight = FontWeight.Medium) },
                            supportingContent = { Text("$n artículos") },
                            trailingContent = {
                                Row {
                                    IconButton(onClick = { editando = c; mostrar = true }) {
                                        Icon(Icons.Filled.Edit, "Editar")
                                    }
                                    IconButton(onClick = { vm.borrarCategoria(c) }) {
                                        Icon(Icons.Filled.Delete, "Borrar")
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { editando = null; mostrar = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Filled.Add, "Nueva categoría") }
    }

    if (mostrar) FormularioCategoria(vm, editando) { mostrar = false }
}

@Composable
private fun FormularioCategoria(vm: TpvViewModel, c: Categoria?, cerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(c?.nombre ?: "") }
    var icono by remember { mutableStateOf(c?.icono ?: "🍽️") }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(if (c == null) "Nueva categoría" else "Editar categoría") },
        text = {
            Column {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Text("Icono", fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(6), modifier = Modifier.height(180.dp)) {
                    items(ICONOS) { ic ->
                        Text(
                            ic,
                            fontSize = 22.sp,
                            modifier = Modifier.padding(6.dp).clickable { icono = ic }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (nombre.isNotBlank()) {
                    vm.guardarCategoria(Categoria(id = c?.id ?: 0, nombre = nombre, icono = icono))
                    cerrar()
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
    )
}

/* ==================== Mesas ==================== */

@Composable
fun MesasScreen(vm: TpvViewModel) {
    var editando by remember { mutableStateOf<Mesa?>(null) }
    var mostrar by remember { mutableStateOf(false) }
    var nuevaZona by remember { mutableStateOf("Salón") }
    var cuantas by remember { mutableStateOf("8") }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Mesas", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("Solo se usan en modo restaurante.", fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Crear varias de golpe", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nuevaZona, { nuevaZona = it }, label = { Text("Zona") },
                        singleLine = true, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(cuantas, { cuantas = it }, label = { Text("Cantidad") },
                        singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = {
                    val n = cuantas.toIntOrNull() ?: 0
                    if (n in 1..50) vm.crearMesas(nuevaZona.ifBlank { "Salón" }, n)
                }) { Text("Crear mesas") }
            }
        }

        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(vm.mesas, key = { it.id }) { m ->
                ListItem(
                    headlineContent = { Text(m.nombre, fontWeight = FontWeight.Medium) },
                    supportingContent = {
                        Text("${m.zona} · ${m.comensales} comensales" +
                                if (m.abierta) " · cuenta abierta" else "")
                    },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { editando = m; mostrar = true }) {
                                Icon(Icons.Filled.Edit, "Editar")
                            }
                            IconButton(onClick = { vm.borrarMesa(m) }) {
                                Icon(Icons.Filled.Delete, "Borrar")
                            }
                        }
                    }
                )
            }
        }
    }

    if (mostrar) FormularioMesa(vm, editando) { mostrar = false }
}

@Composable
private fun FormularioMesa(vm: TpvViewModel, m: Mesa?, cerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(m?.nombre ?: "") }
    var zona by remember { mutableStateOf(m?.zona ?: "Salón") }
    var comensales by remember { mutableStateOf((m?.comensales ?: 2).toString()) }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(if (m == null) "Nueva mesa" else "Editar mesa") },
        text = {
            Column {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre (Mesa 1, Barra 3...)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text("Zona", fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ZONAS.forEach { z ->
                        FilterChip(zona == z, { zona = z }, label = { Text(z) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(comensales, { comensales = it },
                    label = { Text("Comensales") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (nombre.isNotBlank()) {
                    vm.guardarMesa(
                        Mesa(
                            id = m?.id ?: 0, nombre = nombre, zona = zona,
                            comensales = comensales.toIntOrNull() ?: 2,
                            abierta = m?.abierta ?: false
                        )
                    ); cerrar()
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
    )
}
