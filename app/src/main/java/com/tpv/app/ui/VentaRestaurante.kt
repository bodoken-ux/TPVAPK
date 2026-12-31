package com.tpv.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tpv.app.TpvViewModel

/** Pantalla de venta en modo restaurante: la mesa ocupa el ancho completo del salón. */
@Composable
fun VentaRestauranteScreen(vm: TpvViewModel, anchoCarta: androidx.compose.ui.unit.Dp) {
    val mesa = vm.mesaActiva ?: return
    var mostrarProducto by remember { mutableStateOf<Long?>(null) }
    var mostrarAjustes by remember { mutableStateOf(false) }

    val filtrados = vm.productos
        .filter { vm.categoriaActiva == null || it.categoriaId == vm.categoriaActiva }
        .filter { vm.buscar.isBlank() || it.nombre.contains(vm.buscar, ignoreCase = true) }

    Column(Modifier.fillMaxSize()) {
        CabeceraVenta(
            titulo = "${mesa.nombre} · ${mesa.zona}",
            subtitulo = "${mesa.comensales} comensales · ${vm.carrito.size} líneas · " +
                    vm.eur(vm.totalCarrito()),
            onAtras = {
                vm.guardarConsumosMesa()
                vm.cerrarMesa()
            }
        ) {
            AssistChip(
                onClick = { mostrarAjustes = true },
                label = { Text("Impresión") }
            )
        }

        Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                FilaCategorias(
                    categorias = vm.categorias,
                    activa = vm.categoriaActiva,
                    onSeleccionar = { vm.categoriaActiva = it }
                )
                OutlinedTextField(
                    value = vm.buscar,
                    onValueChange = { vm.buscar = it },
                    placeholder = { Text("Buscar producto") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                )
                Spacer(Modifier.height(4.dp))
                RejillaProductos(
                    productos = filtrados,
                    anchoMinimo = anchoCarta,
                    unidadesDe = { vm.unidadesEnTicket(it) },
                    onClick = { vm.anadirAlCarrito(it) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Sin productos en esta categoría.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            VerticalDivider()

            ComandaMesa(vm, Modifier.width(300.dp))
        }
    }

    if (mostrarAjustes) DialogoAjustesRapidos(vm) { mostrarAjustes = false }
    mostrarProducto?.let { id ->
        vm.productos.firstOrNull { it.id == id }?.let { p ->
            DialogoProducto(p, vm) { mostrarProducto = null }
        }
    }
}

/** Panel lateral de la comanda de la mesa abierta. */
@Composable
fun ComandaMesa(vm: TpvViewModel, modifier: Modifier = Modifier) {
    var mostrarCliente by remember { mutableStateOf(false) }
    var mostrarLibre by remember { mutableStateOf(false) }
    var mostrarDescuento by remember { mutableStateOf(false) }
    var comandaEnviada by remember { mutableStateOf(false) }

    Column(modifier.fillMaxHeight().padding(10.dp)) {
        Text("Comanda", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(6.dp))

        TarjetaSelector(
            etiqueta = "Cliente",
            valor = vm.clienteSeleccionado?.nombre ?: "Sin cliente (cuenta de mesa)",
            onClick = { mostrarCliente = true }
        )

        Spacer(Modifier.height(6.dp))

        if (vm.carrito.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Comanda vacía", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(vm.carrito.size) { i ->
                    val l = vm.carrito[i]
                    ListItem(
                        headlineContent = { Text(l.nombre, maxLines = 2) },
                        supportingContent = {
                            Text("${if (l.cantidad % 1.0 == 0.0) l.cantidad.toInt() else l.cantidad} × " +
                                    vm.eur(l.precioConIva) +
                                    if (l.descuento > 0) " · -${l.descuento.toInt()}%" else "")
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(vm.eur(l.importe), fontWeight = FontWeight.SemiBold)
                                IconButton(onClick = { vm.quitarLinea(i) }) {
                                    Icon(Icons.Filled.Delete, "Quitar")
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = androidx.compose.ui.graphics.Color.Transparent
                        )
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { mostrarLibre = true }, modifier = Modifier.weight(1f)) {
                Text("+ Línea", fontSize = 12.sp)
            }
            OutlinedButton(onClick = { mostrarDescuento = true }, modifier = Modifier.weight(1f)) {
                Text(if (vm.descuentoTicket > 0) "-${vm.descuentoTicket.toInt()}%" else "Dto.",
                    fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(6.dp))
        FilaFormaPago(vm)
        Spacer(Modifier.height(4.dp))

        HorizontalDivider()
        if (vm.descuentoTicket > 0)
            LineaImporte("Descuento", "−" + vm.eur(vm.descuentoTicketImporte()))
        LineaImporte("Total mesa", vm.eur(vm.totalCarrito()), destacado = true)

        Button(
            onClick = {
                vm.marcharComanda { comandaEnviada = true }
            },
            enabled = vm.carrito.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
        ) { Text("Marchar comanda") }

        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { vm.guardarConsumosMesa(); vm.cerrarMesa() },
                modifier = Modifier.weight(1f)
            ) { Text("Guardar", fontSize = 13.sp) }
            Button(
                onClick = { vm.emitir { } },
                enabled = vm.carrito.isNotEmpty(),
                modifier = Modifier.weight(1.4f)
            ) { Text("Cobrar", fontWeight = FontWeight.Bold) }
        }
    }

    if (comandaEnviada) {
        AlertDialog(
            onDismissRequest = { comandaEnviada = false },
            title = { Text("Comanda marchada") },
            text = { Text("Las líneas se han marcado como enviadas a cocina.") },
            confirmButton = {
                TextButton(onClick = { comandaEnviada = false }) { Text("Entendido") }
            }
        )
    }
    if (mostrarCliente) SelectorCliente(vm) { mostrarCliente = false }
    if (mostrarLibre) LineaLibre(vm) { mostrarLibre = false }
    if (mostrarDescuento) DialogoDescuento(vm) { mostrarDescuento = false }
}
