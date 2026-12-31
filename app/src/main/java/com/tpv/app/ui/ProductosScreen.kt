package com.tpv.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tpv.app.TpvViewModel
import com.tpv.app.data.Producto

@Composable
fun ProductosScreen(vm: TpvViewModel) {
    var editando by remember { mutableStateOf<Producto?>(null) }
    var mostrar by remember { mutableStateOf(false) }
    var filtro by remember { mutableStateOf(vm.categoriaActiva) }

    val lista = vm.productos
        .filter { filtro == null || it.categoriaId == filtro }
        .filter { vm.buscar.isBlank() || it.nombre.contains(vm.buscar, ignoreCase = true) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Text("Artículos", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(6.dp))

            FilaCategorias(
                categorias = vm.categorias,
                activa = filtro,
                onSeleccionar = { filtro = it }
            )

            OutlinedTextField(
                value = vm.buscar, onValueChange = { vm.buscar = it },
                placeholder = { Text("Buscar artículo") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            )

            if (lista.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Sin artículos.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(Modifier.weight(1f)) {
                    items(lista, key = { it.id }) { p ->
                        val cat = vm.categorias.firstOrNull { it.id == p.categoriaId }
                        ListItem(
                            headlineContent = { Text(p.nombre) },
                            supportingContent = {
                                Text(
                                    "${vm.eur(p.precio)} · IVA ${p.iva}%" +
                                            (cat?.let { " · ${it.icono} ${it.nombre}" } ?: " · Sin categoría")
                                )
                            },
                            trailingContent = {
                                Row {
                                    IconButton(onClick = { editando = p; mostrar = true }) {
                                        Icon(Icons.Filled.Edit, "Editar")
                                    }
                                    IconButton(onClick = { vm.borrarProducto(p) }) {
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
        ) { Icon(Icons.Filled.Add, "Nuevo artículo") }
    }

    if (mostrar) FormularioProducto(vm, editando) { mostrar = false }
}

@Composable
private fun FormularioProducto(vm: TpvViewModel, p: Producto?, cerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(p?.nombre ?: "") }
    var precio by remember { mutableStateOf(p?.precio?.toString() ?: "") }
    var iva by remember { mutableStateOf((p?.iva ?: vm.ajustes.ivaPorDefecto).toString()) }
    var codigo by remember { mutableStateOf(p?.codigoBarras ?: "") }
    var categoriaId by remember { mutableStateOf(p?.categoriaId) }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(if (p == null) "Nuevo artículo" else "Editar artículo") },
        text = {
            Column(Modifier.heightIn(max = 460.dp)) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(precio, { precio = it }, label = { Text("Precio con IVA") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1.3f))
                    OutlinedTextField(iva, { iva = it }, label = { Text("IVA %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(codigo, { codigo = it }, label = { Text("Código de barras") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())

                Spacer(Modifier.height(10.dp))
                Text("Categoría", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilaCategorias(
                    categorias = vm.categorias,
                    activa = categoriaId,
                    onSeleccionar = { categoriaId = it }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val pr = precio.replace(",", ".").toDoubleOrNull() ?: 0.0
                if (nombre.isNotBlank() && pr > 0) {
                    vm.guardarProducto(
                        Producto(
                            id = p?.id ?: 0, nombre = nombre, precio = pr,
                            iva = iva.toIntOrNull() ?: 21,
                            codigoBarras = codigo, categoriaId = categoriaId
                        )
                    ); cerrar()
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
    )
}
