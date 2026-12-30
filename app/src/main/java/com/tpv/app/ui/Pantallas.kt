package com.tpv.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tpv.app.EnviarFactura
import com.tpv.app.TpvViewModel
import com.tpv.app.data.Ajustes
import com.tpv.app.data.Cliente
import com.tpv.app.data.Factura
import com.tpv.app.data.Producto

/* ==================== TPV (venta) ==================== */

@Composable
fun TpvScreen(vm: TpvViewModel) {
    var buscar by remember { mutableStateOf("") }
    var mostrarCliente by remember { mutableStateOf(false) }
    var mostrarLibre by remember { mutableStateOf(false) }

    val filtrados = vm.productos.filter {
        buscar.isBlank() || it.nombre.contains(buscar, ignoreCase = true) ||
                it.codigoBarras.contains(buscar)
    }

    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxHeight()) {
            OutlinedTextField(
                value = buscar,
                onValueChange = { buscar = it },
                label = { Text("Buscar producto") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            )
            if (filtrados.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No hay productos. Añádelos en la pestaña Productos.", color = Color.Gray)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = PaddingValues(8.dp)
                ) {
                    items(filtrados, key = { it.id }) { p ->
                        Card(
                            Modifier.padding(6.dp).fillMaxWidth()
                                .clickable { vm.anadirAlCarrito(p) }
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(p.nombre, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Spacer(Modifier.height(4.dp))
                                Text(vm.eur(p.precio), fontSize = 16.sp)
                                Text("IVA ${p.iva}%", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }

        VerticalDivider()

        Column(Modifier.width(320.dp).fillMaxHeight().padding(8.dp)) {
            Text("Ticket", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(6.dp))

            Card(Modifier.fillMaxWidth().clickable { mostrarCliente = true }) {
                Column(Modifier.padding(10.dp)) {
                    Text("Cliente", fontSize = 11.sp, color = Color.Gray)
                    Text(
                        vm.clienteSeleccionado?.let { "${it.nombre}${if (it.email.isNotBlank()) " · " + it.email else ""}" }
                            ?: "Consumidor final (ticket simplificado)",
                        fontWeight = FontWeight.Medium, maxLines = 2
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            LazyColumn(Modifier.weight(1f)) {
                items(vm.carrito.size) { i ->
                    val l = vm.carrito[i]
                    ListItem(
                        headlineContent = { Text(l.concepto, maxLines = 2) },
                        supportingContent = { Text("${l.cantidad} × ${vm.eur(l.precioConIva)} · IVA ${l.iva}%") },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(vm.eur(l.importe), fontWeight = FontWeight.SemiBold)
                                IconButton(onClick = { vm.quitarLinea(i) }) {
                                    Icon(Icons.Filled.Delete, "Quitar")
                                }
                            }
                        }
                    )
                }
            }

            if (vm.carrito.isEmpty()) {
                TextButton(onClick = { mostrarLibre = true }) { Text("+ Línea libre") }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pago:", fontSize = 12.sp)
                Spacer(Modifier.width(6.dp))
                listOf("Efectivo", "Tarjeta", "Bizum", "Transferencia").forEach { fp ->
                    FilterChip(
                        selected = vm.formaPago == fp,
                        onClick = { vm.formaPago = fp },
                        label = { Text(fp, fontSize = 11.sp) },
                        modifier = Modifier.padding(2.dp)
                    )
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TOTAL", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(vm.eur(vm.totalCarrito()), fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Base / IVA", fontSize = 11.sp, color = Color.Gray)
                val (_, base, iva) = vm.desglose()
                Text("${vm.eur(base)} / ${vm.eur(iva)}", fontSize = 11.sp, color = Color.Gray)
            }

            Button(
                onClick = { vm.emitir { } },
                enabled = vm.carrito.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) { Text("Cobrar y emitir") }
            TextButton(onClick = { vm.vaciarCarrito() }, modifier = Modifier.fillMaxWidth()) {
                Text("Vaciar")
            }
        }
    }

    if (mostrarCliente) SelectorCliente(vm) { mostrarCliente = false }
    if (mostrarLibre) LineaLibre(vm) { mostrarLibre = false }
}

@Composable
private fun SelectorCliente(vm: TpvViewModel, cerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Asociar cliente") },
        text = {
            LazyColumn {
                item {
                    ListItem(
                        headlineContent = { Text("Consumidor final") },
                        modifier = Modifier.clickable {
                            vm.clienteSeleccionado = null; cerrar()
                        }
                    )
                }
                items(vm.clientes, key = { it.id }) { c ->
                    ListItem(
                        headlineContent = { Text(c.nombre) },
                        supportingContent = { Text(listOf(c.nif, c.email).filter { it.isNotBlank() }.joinToString(" · ")) },
                        modifier = Modifier.clickable {
                            vm.clienteSeleccionado = c; cerrar()
                        }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text("Cerrar") } }
    )
}

@Composable
private fun LineaLibre(vm: TpvViewModel, cerrar: () -> Unit) {
    var concepto by remember { mutableStateOf("") }
    var cantidad by remember { mutableStateOf("1") }
    var precio by remember { mutableStateOf("") }
    var iva by remember { mutableStateOf(vm.ajustes.ivaPorDefecto.toString()) }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Línea libre") },
        text = {
            Column {
                OutlinedTextField(concepto, { concepto = it }, label = { Text("Concepto") }, singleLine = true)
                OutlinedTextField(cantidad, { cantidad = it }, label = { Text("Cantidad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(precio, { precio = it }, label = { Text("Precio con IVA") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(iva, { iva = it }, label = { Text("IVA %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val c = cantidad.replace(",", ".").toDoubleOrNull() ?: 1.0
                val p = precio.replace(",", ".").toDoubleOrNull() ?: 0.0
                val i = iva.toIntOrNull() ?: 21
                if (concepto.isNotBlank() && p > 0) {
                    vm.anadirLibre(concepto, c, p, i); cerrar()
                }
            }) { Text("Añadir") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
    )
}

/* ==================== Historial ==================== */

@Composable
fun HistorialScreen(vm: TpvViewModel) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Facturas emitidas", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(8.dp))
        if (vm.facturas.isEmpty()) {
            Text("Todavía no has emitido ninguna factura.", color = Color.Gray)
        } else {
            LazyColumn {
                items(vm.facturas, key = { it.id }) { f ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${f.serie}-${f.numero}", fontWeight = FontWeight.Bold)
                                Text(vm.eur(f.total), fontWeight = FontWeight.Bold)
                            }
                            Text(vm.formatearFecha(f.fecha), fontSize = 12.sp, color = Color.Gray)
                            if (f.clienteNombre.isNotBlank())
                                Text(f.clienteNombre, fontSize = 12.sp)
                            if (f.estado == "ANULADA")
                                Text("ANULADA por ${f.anuladaPor}", fontSize = 12.sp, color = Color.Red)
                            Spacer(Modifier.height(6.dp))
                            Row {
                                TextButton(onClick = {
                                    vm.rutaPdf(f) { ruta -> if (ruta != null) EnviarFactura.abrirPdf(ctx, ruta) }
                                }) { Icon(Icons.Filled.PictureAsPdf, null); Text(" PDF") }
                                TextButton(
                                    enabled = f.clienteEmail.isNotBlank() && f.estado == "EMITIDA",
                                    onClick = {
                                        vm.rutaPdf(f) { ruta ->
                                            if (ruta == null) return@rutaPdf
                                            val a = vm.ajustes
                                            EnviarFactura.porGmail(
                                                ctx, f.clienteEmail,
                                                "Factura ${f.serie}-${f.numero} · ${a.emisorNombre}",
                                                "Estimado/a ${f.clienteNombre}:\n\n" +
                                                        "Adjuntamos la factura ${f.serie}-${f.numero} " +
                                                        "de fecha ${vm.formatearFechaCorta(f.fecha)} " +
                                                        "por importe de ${vm.eur(f.total)}.\n\n" +
                                                        "Un saludo,\n${a.emisorNombre}",
                                                ruta
                                            )
                                        }
                                    }
                                ) { Icon(Icons.Filled.Mail, null); Text(" Enviar") }
                                if (f.estado == "EMITIDA") {
                                    TextButton(onClick = { vm.anular(f) }) { Text("Anular") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ==================== Productos ==================== */

@Composable
fun ProductosScreen(vm: TpvViewModel) {
    var editando by remember { mutableStateOf<Producto?>(null) }
    var mostrar by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Text("Productos", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(vm.productos, key = { it.id }) { p ->
                    ListItem(
                        headlineContent = { Text(p.nombre) },
                        supportingContent = { Text("${vm.eur(p.precio)} · IVA ${p.iva}%") },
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
        FloatingActionButton(
            onClick = { editando = null; mostrar = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Filled.Add, "Añadir producto") }
    }

    if (mostrar) FormularioProducto(vm, editando) { mostrar = false }
}

@Composable
private fun FormularioProducto(vm: TpvViewModel, p: Producto?, cerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(p?.nombre ?: "") }
    var precio by remember { mutableStateOf(p?.precio?.toString() ?: "") }
    var iva by remember { mutableStateOf((p?.iva ?: vm.ajustes.ivaPorDefecto).toString()) }
    var codigo by remember { mutableStateOf(p?.codigoBarras ?: "") }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(if (p == null) "Nuevo producto" else "Editar producto") },
        text = {
            Column {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(precio, { precio = it }, label = { Text("Precio con IVA") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(iva, { iva = it }, label = { Text("IVA % (21, 10, 4, 0)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(codigo, { codigo = it }, label = { Text("Código de barras (opcional)") },
                    singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val pr = precio.replace(",", ".").toDoubleOrNull() ?: 0.0
                val iv = iva.toIntOrNull() ?: 21
                if (nombre.isNotBlank() && pr > 0) {
                    vm.guardarProducto(
                        Producto(
                            id = p?.id ?: 0,
                            nombre = nombre,
                            precio = pr,
                            iva = iv,
                            codigoBarras = codigo
                        )
                    ); cerrar()
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
    )
}

/* ==================== Clientes ==================== */

@Composable
fun ClientesScreen(vm: TpvViewModel) {
    var editando by remember { mutableStateOf<Cliente?>(null) }
    var mostrar by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Text("Clientes", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(vm.clientes, key = { it.id }) { c ->
                    ListItem(
                        headlineContent = { Text(c.nombre) },
                        supportingContent = {
                            Text(listOf(c.nif, c.email, c.ciudad).filter { it.isNotBlank() }.joinToString(" · "))
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { editando = c; mostrar = true }) {
                                    Icon(Icons.Filled.Edit, "Editar")
                                }
                                IconButton(onClick = { vm.borrarCliente(c) }) {
                                    Icon(Icons.Filled.Delete, "Borrar")
                                }
                            }
                        }
                    )
                }
            }
        }
        FloatingActionButton(
            onClick = { editando = null; mostrar = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Filled.Add, "Añadir cliente") }
    }

    if (mostrar) FormularioCliente(vm, editando) { mostrar = false }
}

@Composable
private fun FormularioCliente(vm: TpvViewModel, c: Cliente?, cerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(c?.nombre ?: "") }
    var nif by remember { mutableStateOf(c?.nif ?: "") }
    var direccion by remember { mutableStateOf(c?.direccion ?: "") }
    var cp by remember { mutableStateOf(c?.cp ?: "") }
    var ciudad by remember { mutableStateOf(c?.ciudad ?: "") }
    var provincia by remember { mutableStateOf(c?.provincia ?: "") }
    var email by remember { mutableStateOf(c?.email ?: "") }
    var telefono by remember { mutableStateOf(c?.telefono ?: "") }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(if (c == null) "Nuevo cliente" else "Editar cliente") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre o razón social") }, singleLine = true)
                OutlinedTextField(nif, { nif = it }, label = { Text("NIF / CIF") }, singleLine = true)
                OutlinedTextField(direccion, { direccion = it }, label = { Text("Dirección") }, singleLine = true)
                OutlinedTextField(cp, { cp = it }, label = { Text("Código postal") }, singleLine = true)
                OutlinedTextField(ciudad, { ciudad = it }, label = { Text("Ciudad") }, singleLine = true)
                OutlinedTextField(provincia, { provincia = it }, label = { Text("Provincia") }, singleLine = true)
                OutlinedTextField(email, { email = it }, label = { Text("Correo electrónico") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true)
                OutlinedTextField(telefono, { telefono = it }, label = { Text("Teléfono") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (nombre.isNotBlank()) {
                    vm.guardarCliente(
                        Cliente(
                            id = c?.id ?: 0, nombre = nombre, nif = nif, direccion = direccion,
                            cp = cp, ciudad = ciudad, provincia = provincia,
                            email = email, telefono = telefono
                        )
                    ); cerrar()
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } }
    )
}
