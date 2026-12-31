package com.tpv.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import com.tpv.app.data.Cliente
import com.tpv.app.data.Producto

/* ==================== Pantalla de venta · modo tienda ==================== */

@Composable
fun VentaTiendaScreen(vm: TpvViewModel, mostrarCarrito: Boolean, onAlternarCarrito: () -> Unit) {
    val filtrados = vm.productos
        .filter { vm.categoriaActiva == null || it.categoriaId == vm.categoriaActiva }
        .filter {
            vm.buscar.isBlank() || it.nombre.contains(vm.buscar, ignoreCase = true) ||
                    it.codigoBarras.contains(vm.buscar)
        }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CabeceraVenta(
                titulo = "TPV · Tienda",
                subtitulo = "IVA ${vm.ajustes.ivaPorDefecto}% · Serie ${vm.ajustes.serie}"
            ) {
                BadgedBox(badge = {
                    if (vm.carrito.isNotEmpty()) Badge { Text(vm.carrito.size.toString()) }
                }) {
                    IconButton(onClick = onAlternarCarrito) {
                        Icon(Icons.Filled.Add, "Carrito")
                    }
                }
            }

            FilaCategorias(
                categorias = vm.categorias,
                activa = vm.categoriaActiva,
                onSeleccionar = { vm.categoriaActiva = it }
            )

            OutlinedTextField(
                value = vm.buscar,
                onValueChange = { vm.buscar = it },
                placeholder = { Text("Buscar o escanear código") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(4.dp))

            RejillaProductos(
                productos = filtrados,
                anchoMinimo = 112.dp,
                unidadesDe = { vm.unidadesEnTicket(it) },
                onClick = { vm.anadirAlCarrito(it) },
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    "No hay productos en esta categoría.\nAñádelos en la pestaña Productos.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (vm.carrito.isNotEmpty() && !mostrarCarrito) {
                BarraTotal(
                    unidades = vm.carrito.size,
                    total = vm.eur(vm.totalCarrito()),
                    onClick = onAlternarCarrito
                )
            }
        }
    }
}

/** Barra inferior siempre visible con el total del ticket en curso. */
@Composable
fun BarraTotal(unidades: Int, total: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        tonalElevation = 6.dp,
        onClick = onClick
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$unidades art.", color = MaterialTheme.colorScheme.onPrimary, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Text(total, color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            Text("Ver ticket ›", color = MaterialTheme.colorScheme.onPrimary, fontSize = 14.sp)
        }
    }
}

/* ==================== Carrito / ticket ==================== */

@Composable
fun CarritoTienda(vm: TpvViewModel, compacto: Boolean = false) {
    var mostrarCliente by remember { mutableStateOf(false) }
    var mostrarLibre by remember { mutableStateOf(false) }
    var mostrarDescuento by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Ticket", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            if (vm.carrito.isNotEmpty()) {
                TextButton(onClick = { vm.vaciarCarrito() }) { Text("Vaciar") }
            }
        }

        TarjetaSelector(
            etiqueta = "Cliente",
            valor = vm.clienteSeleccionado?.let {
                "${it.nombre}${if (it.email.isNotBlank()) " · " + it.email else ""}"
            } ?: "Consumidor final (factura simplificada)",
            onClick = { mostrarCliente = true }
        )

        Spacer(Modifier.height(6.dp))

        if (vm.carrito.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Sin artículos.\nToca los productos para añadirlos.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(vm.carrito.size) { i ->
                    val l = vm.carrito[i]
                    ListItem(
                        headlineContent = { Text(l.nombre, maxLines = 2) },
                        supportingContent = {
                            Text(
                                "${
                                    if (l.cantidad % 1.0 == 0.0) l.cantidad.toInt().toString()
                                    else String.format(java.util.Locale("es", "ES"), "%.1f", l.cantidad)
                                } × ${vm.eur(l.precioConIva)} · IVA ${l.iva}%" +
                                        if (l.descuento > 0) " · -${l.descuento.toInt()}%" else ""
                            )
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
            if (vm.carrito.isNotEmpty()) {
                OutlinedButton(onClick = { mostrarDescuento = true }, modifier = Modifier.weight(1f)) {
                    Text(
                        if (vm.descuentoTicket > 0) "-${vm.descuentoTicket.toInt()}% dto."
                        else "Descuento",
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        FilaFormaPago(vm)
        Spacer(Modifier.height(4.dp))

        HorizontalDivider()
        LineaImporte("Subtotal", vm.eur(vm.brutoCarrito()))
        if (vm.descuentoTicket > 0)
            LineaImporte("Descuento ${vm.descuentoTicket.toInt()}%", "−" + vm.eur(vm.descuentoTicketImporte()))
        if (vm.propina > 0) LineaImporte("Propina", vm.eur(vm.propina))
        LineaImporte("Total", vm.eur(vm.totalCarrito()), destacado = true)

        if (vm.formaPago == "Efectivo" && vm.carrito.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = vm.efectivoEntregado,
                    onValueChange = { vm.efectivoEntregado = it },
                    label = { Text("Entregado") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Cambio", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(vm.eur(vm.cambio().coerceAtLeast(0.0)),
                        fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { vm.propina = if (vm.propina > 0) 0.0 else 1.0 },
                modifier = Modifier.weight(1f)
            ) { Text(if (vm.propina > 0) "Quitar propina" else "+ Propina", fontSize = 12.sp) }
            if (vm.propina > 0) {
                OutlinedTextField(
                    value = vm.propina.toString(),
                    onValueChange = { vm.propina = it.replace(",", ".").toDoubleOrNull() ?: 0.0 },
                    label = { Text("€") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.width(90.dp)
                )
            }
        }

        Button(
            onClick = { vm.emitir { } },
            enabled = vm.carrito.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)
        ) {
            Text(
                if (vm.clienteSeleccionado == null) "Cobrar · Ticket"
                else "Cobrar · Factura",
                fontSize = 16.sp, fontWeight = FontWeight.Bold
            )
        }
    }

    if (mostrarCliente) SelectorCliente(vm) { mostrarCliente = false }
    if (mostrarLibre) LineaLibre(vm) { mostrarLibre = false }
    if (mostrarDescuento) DialogoDescuento(vm) { mostrarDescuento = false }
}

@Composable
fun TarjetaSelector(etiqueta: String, valor: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(etiqueta, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, fontWeight = FontWeight.Medium, maxLines = 2, fontSize = 14.sp)
        }
    }
}

@Composable
fun FilaFormaPago(vm: TpvViewModel) {
    var desplegado by remember { mutableStateOf(false) }
    val opciones = listOf("Efectivo", "Tarjeta", "Bizum", "Transferencia")
    Box {
        OutlinedButton(onClick = { desplegado = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Pago: ${vm.formaPago}")
        }
        DropdownMenu(expanded = desplegado, onDismissRequest = { desplegado = false }) {
            opciones.forEach { o ->
                DropdownMenuItem(
                    text = { Text(o) },
                    onClick = { vm.formaPago = o; desplegado = false }
                )
            }
        }
    }
}

@Composable
fun DialogoDescuento(vm: TpvViewModel, cerrar: () -> Unit) {
    var valor by remember { mutableStateOf(vm.descuentoTicket.toString()) }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Descuento del ticket") },
        text = {
            Column {
                Text("Porcentaje sobre el total del ticket", fontSize = 13.sp)
                OutlinedTextField(
                    value = valor, onValueChange = { valor = it },
                    label = { Text("% de descuento") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Text("10 % · 15 % · 20 %", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.descuentoTicket = (valor.replace(",", ".").toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
                cerrar()
            }) { Text("Aplicar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
    )
}

@Composable
fun SelectorCliente(vm: TpvViewModel, cerrar: () -> Unit) {
    var filtro by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Asociar cliente") },
        text = {
            Column {
                OutlinedTextField(
                    value = filtro, onValueChange = { filtro = it },
                    label = { Text("Buscar cliente") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    item {
                        ListItem(
                            headlineContent = { Text("Consumidor final") },
                            supportingContent = { Text("Emite factura simplificada") },
                            modifier = Modifier.clickable { vm.clienteSeleccionado = null; cerrar() }
                        )
                    }
                    items(
                        vm.clientes.filter {
                            filtro.isBlank() || it.nombre.contains(filtro, ignoreCase = true) ||
                                    it.nif.contains(filtro) || it.email.contains(filtro, ignoreCase = true)
                        },
                        key = { it.id }
                    ) { c ->
                        ListItem(
                            headlineContent = { Text(c.nombre) },
                            supportingContent = {
                                Text(listOf(c.nif, c.email).filter { it.isNotBlank() }.joinToString(" · "))
                            },
                            modifier = Modifier.clickable { vm.clienteSeleccionado = c; cerrar() }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text("Cerrar") } }
    )
}

@Composable
fun LineaLibre(vm: TpvViewModel, cerrar: () -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var cantidad by remember { mutableStateOf("1") }
    var precio by remember { mutableStateOf("") }
    var iva by remember { mutableStateOf(vm.ajustes.ivaPorDefecto.toString()) }
    var descuento by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Línea libre") },
        text = {
            Column {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Concepto") }, singleLine = true)
                OutlinedTextField(cantidad, { cantidad = it }, label = { Text("Cantidad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(precio, { precio = it }, label = { Text("Precio con IVA") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(iva, { iva = it }, label = { Text("IVA %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(descuento, { descuento = it }, label = { Text("Dto. %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val c = cantidad.replace(",", ".").toDoubleOrNull() ?: 1.0
                val p = precio.replace(",", ".").toDoubleOrNull() ?: 0.0
                val i = iva.toIntOrNull() ?: 21
                val d = descuento.replace(",", ".").toDoubleOrNull() ?: 0.0
                if (nombre.isNotBlank() && p > 0) { vm.anadirLibre(nombre, c, p, i, d); cerrar() }
            }) { Text("Añadir") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
    )
}

/* ==================== Selector de mesa (capa intermedia) ==================== */

@Composable
fun CapaMesas(vm: TpvViewModel) {
    val libres = vm.mesas.count { !it.abierta }
    Column(Modifier.fillMaxSize()) {
        CabeceraVenta(
            titulo = "TPV · Restaurante",
            subtitulo = "${libres} libres · ${vm.mesas.size} en total"
        ) {
            TextButton(onClick = { vm.cambiarModo("TIENDA") }) { Text("Modo tienda") }
        }
        if (vm.mesas.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Sin mesas configuradas.\nCréalas en Ajustes → Mesas.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.mesas, key = { it.id }) { m ->
                    Card(onClick = { vm.abrirMesa(m) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.nombre, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text("${m.zona} · ${m.comensales} comensales",
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (m.abierta) {
                                AssistChip(onClick = { vm.abrirMesa(m) }, label = { Text("Cuenta abierta") })
                            } else {
                                Text("Libre", fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ==================== Ajustes rápidos ==================== */

@Composable
fun DialogoAjustesRapidos(vm: TpvViewModel, cerrar: () -> Unit) {
    var plantilla by remember { mutableStateOf(vm.ajustes.plantilla) }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Impresión") },
        text = {
            Column {
                Text("Plantilla de documento", fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(plantilla == "A4", { plantilla = "A4" }, label = { Text("A4 / D4") })
                    FilterChip(plantilla == "TERMICA_80", { plantilla = "TERMICA_80" },
                        label = { Text("Térmica 80") })
                    FilterChip(plantilla == "TERMICA_58", { plantilla = "TERMICA_58" },
                        label = { Text("Térmica 58") })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.guardarAjustes(vm.ajustes.copy(
                    plantilla = plantilla,
                    anchoTermicaMm = if (plantilla == "TERMICA_58") 58 else 80
                ))
                cerrar()
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
    )
}

/* ==================== Producto pulsado largo ==================== */

@Composable
fun DialogoProducto(producto: Producto, vm: TpvViewModel, cerrar: () -> Unit) {
    val unidades = vm.unidadesEnTicket(producto.id)
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(producto.nombre) },
        text = {
            Column {
                Text("${vm.eur(producto.precio)} · IVA ${producto.iva}%", fontSize = 15.sp)
                if (unidades > 0)
                    Text("En el ticket: ${if (unidades % 1.0 == 0.0) unidades.toInt() else unidades}",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { vm.anadirAlCarrito(producto) }) { Text("+1") }
                    FilledTonalButton(onClick = {
                        vm.anadirLibre(producto.nombre, 0.5, producto.precio, producto.iva); cerrar()
                    }) { Text("½") }
                    FilledTonalButton(onClick = {
                        vm.anadirLibre(producto.nombre, 2.0, producto.precio, producto.iva); cerrar()
                    }) { Text("×2") }
                }
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text("Cerrar") } }
    )
}
