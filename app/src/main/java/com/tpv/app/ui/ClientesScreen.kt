package com.tpv.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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

@Composable
fun ClientesScreen(vm: TpvViewModel) {
    var editando by remember { mutableStateOf<Cliente?>(null) }
    var mostrar by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Text("Clientes", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("Con correo guardado, el envío de la factura queda a un toque.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))

            if (vm.clientes.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Sin clientes.\nAñade el primero con el botón +",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            } else {
                LazyColumn {
                    items(vm.clientes, key = { it.id }) { c ->
                        ListItem(
                            headlineContent = { Text(c.nombre, fontWeight = FontWeight.Medium) },
                            supportingContent = {
                                Text(
                                    listOf(c.nif, c.email, c.ciudad)
                                        .filter { it.isNotBlank() }.joinToString(" · ")
                                )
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
        }
        FloatingActionButton(
            onClick = { editando = null; mostrar = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) { Icon(Icons.Filled.Add, "Nuevo cliente") }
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
            Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 460.dp)) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre o razón social") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(nif, { nif = it }, label = { Text("NIF / CIF") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(direccion, { direccion = it }, label = { Text("Dirección") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cp, { cp = it }, label = { Text("CP") },
                        singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(ciudad, { ciudad = it }, label = { Text("Ciudad") },
                        singleLine = true, modifier = Modifier.weight(1.6f))
                }
                OutlinedTextField(provincia, { provincia = it }, label = { Text("Provincia") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(email, { email = it }, label = { Text("Correo electrónico") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(telefono, { telefono = it }, label = { Text("Teléfono") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true, modifier = Modifier.fillMaxWidth())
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
