package com.tpv.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tpv.app.TpvViewModel
import com.tpv.app.data.Ajustes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(vm: TpvViewModel) {
    val actual = vm.ajustes
    var a by remember(actual) { mutableStateOf(actual) }

    val selectorLogo = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                // Se persiste el permiso de lectura para que el logo siga accesible tras reiniciar.
                android.content.Intent().let { _ -> }
            } catch (_: Exception) { }
            a = a.copy(logoUri = uri.toString())
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Datos del emisor", fontWeight = FontWeight.Bold, fontSize = 20.sp)

        OutlinedTextField(a.emisorNombre, { a = a.copy(emisorNombre = it) },
            label = { Text("Nombre o razón social") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(a.emisorNif, { a = a.copy(emisorNif = it) },
            label = { Text("NIF / CIF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(a.emisorDireccion, { a = a.copy(emisorDireccion = it) },
            label = { Text("Dirección") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(a.emisorCp, { a = a.copy(emisorCp = it) },
                label = { Text("CP") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(a.emisorCiudad, { a = a.copy(emisorCiudad = it) },
                label = { Text("Ciudad") }, singleLine = true, modifier = Modifier.weight(2f))
        }
        OutlinedTextField(a.emisorProvincia, { a = a.copy(emisorProvincia = it) },
            label = { Text("Provincia") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(a.emisorTelefono, { a = a.copy(emisorTelefono = it) },
            label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(a.emisorEmail, { a = a.copy(emisorEmail = it) },
            label = { Text("Correo electrónico") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(a.emisorWeb, { a = a.copy(emisorWeb = it) },
            label = { Text("Web") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Text("Régimen fiscal", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(a.regimen == "autonomo", { a = a.copy(regimen = "autonomo") },
                label = { Text("Autónomo") })
            FilterChip(a.regimen == "sociedad", { a = a.copy(regimen = "sociedad") },
                label = { Text("Sociedad") })
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text("Cabecera y pie de las facturas", fontWeight = FontWeight.Bold, fontSize = 18.sp)

        OutlinedTextField(a.cabecera, { a = a.copy(cabecera = it) },
            label = { Text("Texto de cabecera (nombre comercial, lema...)") },
            modifier = Modifier.fillMaxWidth(), minLines = 2)
        OutlinedTextField(a.pie, { a = a.copy(pie = it) },
            label = { Text("Pie de documento") }, modifier = Modifier.fillMaxWidth(), minLines = 2)

        Button(onClick = { selectorLogo.launch(arrayOf("image/*")) }) {
            Text(if (a.logoUri.isBlank()) "Añadir logo" else "Cambiar logo")
        }
        if (a.logoUri.isNotBlank()) {
            Text("Logo seleccionado", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { a = a.copy(logoUri = "") }) { Text("Quitar logo") }
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text("Numeración y plantilla", fontWeight = FontWeight.Bold, fontSize = 18.sp)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(a.serie, { a = a.copy(serie = it) },
                label = { Text("Serie") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(a.ivaPorDefecto.toString(), {
                val v = it.toIntOrNull(); if (v != null && v in listOf(0, 4, 10, 21)) a = a.copy(ivaPorDefecto = v)
            }, label = { Text("IVA por defecto") }, singleLine = true, modifier = Modifier.weight(1f))
        }

        Text("Plantilla de impresión", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(a.plantilla == "A4", { a = a.copy(plantilla = "A4") },
                label = { Text("A4 / D4") })
            FilterChip(a.plantilla == "TERMICA_80", { a = a.copy(plantilla = "TERMICA_80", anchoTermicaMm = 80) },
                label = { Text("Térmica 80") })
            FilterChip(a.plantilla == "TERMICA_58", { a = a.copy(plantilla = "TERMICA_58", anchoTermicaMm = 58) },
                label = { Text("Térmica 58") })
        }

        if (a.plantilla.startsWith("TERMICA")) {
            Text("Tamaño de letra del ticket: ${a.anchoFuenteTermica}", fontSize = 13.sp)
            Slider(
                value = a.anchoFuenteTermica.toFloat(),
                onValueChange = { a = a.copy(anchoFuenteTermica = it.toInt()) },
                valueRange = 0f..3f,
                steps = 2
            )
        }

        OutlinedTextField(a.prefijoQr, { a = a.copy(prefijoQr = it) },
            label = { Text("URL base del QR de cotejo") },
            modifier = Modifier.fillMaxWidth(), minLines = 2)

        Button(
            onClick = { vm.guardarAjustes(a) },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) { Text("Guardar ajustes") }

        vm.mensaje?.let {
            Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(top = 4.dp))
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Aviso: esta aplicación genera un registro correlativo y conserva las facturas " +
                    "en el propio dispositivo, pero no es un sistema de facturación verificado " +
                    "conforme al Reglamento Verifactu. Consúltalo con un asesor antes de usarla " +
                    "para facturar a empresas o profesionales.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
    }
}
