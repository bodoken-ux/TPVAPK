package com.tpv.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tpv.app.EnviarFactura
import com.tpv.app.TpvViewModel

@Composable
fun HistorialScreen(vm: TpvViewModel) {
    val ctx = LocalContext.current
    var filtro by remember { mutableStateOf("Todas") }
    var cierre by remember { mutableStateOf<TpvViewModel.Cierre?>(null) }

    val lista = when (filtro) {
        "Hoy" -> vm.facturas.filter {
            vm.formatearFechaCorta(it.fecha) == vm.formatearFechaCorta(System.currentTimeMillis())
        }
        "Anuladas" -> vm.facturas.filter { it.estado == "ANULADA" }
        else -> vm.facturas
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Documentos", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { vm.cierreDeHoy { cierre = it } }) { Text("Cierre de caja") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todas", "Hoy", "Anuladas").forEach { f ->
                FilterChip(filtro == f, { filtro = f }, label = { Text(f) })
            }
        }
        Spacer(Modifier.height(8.dp))

        if (lista.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hay documentos en este filtro.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn {
                items(lista, key = { it.id }) { f ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${f.serie}-${f.numero}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(vm.eur(f.total), fontWeight = FontWeight.Bold)
                            }
                            Text(
                                vm.formatearFecha(f.fecha) +
                                        if (f.mesaNombre.isNotBlank()) " · ${f.mesaNombre}" else "",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (f.clienteNombre.isNotBlank()) Text(f.clienteNombre, fontSize = 13.sp)
                            if (f.descuento > 0)
                                Text("Descuento aplicado: ${vm.eur(f.descuento)}", fontSize = 12.sp)
                            if (f.estado == "ANULADA")
                                Text("ANULADA por ${f.anuladaPor}", fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error)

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
                                                        "Adjuntamos la factura ${f.serie}-${f.numero} de fecha " +
                                                        "${vm.formatearFechaCorta(f.fecha)} por importe de " +
                                                        "${vm.eur(f.total)}.\n\nUn saludo,\n${a.emisorNombre}",
                                                ruta
                                            )
                                        }
                                    }
                                ) { Icon(Icons.Filled.Mail, null); Text(" Enviar") }

                                TextButton(onClick = {
                                    vm.rutaPdf(f) { ruta -> if (ruta != null) EnviarFactura.compartir(ctx, ruta) }
                                }) { Icon(Icons.Filled.Share, null); Text(" Compartir") }

                                if (f.estado == "EMITIDA") {
                                    TextButton(onClick = { vm.anular(f) }) { Text("Anular") }
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { vm.borrarFactura(f) }) {
                                    Icon(Icons.Filled.Delete, "Borrar del historial")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    cierre?.let { c ->
        AlertDialog(
            onDismissRequest = { cierre = null },
            title = { Text("Cierre de caja de hoy") },
            text = {
                Column {
                    LineaImporte("Documentos", c.tickets.toString())
                    LineaImporte("IVA repercutido", vm.eur(c.iva))
                    LineaImporte("Descuentos", vm.eur(c.descuentos))
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    LineaImporte("TOTAL", vm.eur(c.total), destacado = true)
                    Spacer(Modifier.height(8.dp))
                    Text("Por forma de pago", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    c.porFormaPago.forEach { (fp, t) -> LineaImporte(fp, vm.eur(t)) }
                }
            },
            confirmButton = { TextButton(onClick = { cierre = null }) { Text("Cerrar") } }
        )
    }
}
