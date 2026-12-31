package com.tpv.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tpv.app.data.Categoria
import com.tpv.app.data.Producto

/** Tarjeta de producto con nombre, precio y, si procede, unidades ya en el ticket. */
@Composable
fun TarjetaProducto(
    p: Producto,
    unidades: Double,
    ancho: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.width(ancho).height(if (ancho > 130.dp) ancho * 0.82f else 92.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (unidades > 0) scheme.primaryContainer else scheme.surfaceContainerHigh,
        border = BorderStroke(
            if (unidades > 0) 2.dp else 1.dp,
            if (unidades > 0) scheme.primary else scheme.outlineVariant
        ),
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize().padding(10.dp)) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    p.nombre,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (unidades > 0) scheme.onPrimaryContainer else scheme.onSurface
                )
                Column {
                    Text(
                        String.format(java.util.Locale("es", "ES"), "%.2f €", p.precio),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (unidades > 0) scheme.onPrimaryContainer else scheme.onSurface
                    )
                    Text(
                        "IVA ${p.iva}%",
                        fontSize = 10.sp,
                        color = if (unidades > 0) scheme.onPrimaryContainer.copy(alpha = 0.75f)
                        else scheme.onSurfaceVariant
                    )
                }
            }
            if (unidades > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.primary,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        if (unidades % 1.0 == 0.0) unidades.toInt().toString()
                        else String.format(java.util.Locale("es", "ES"), "%.1f", unidades),
                        color = scheme.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/** Fila horizontal de pestañas de categoría. */
@Composable
fun FilaCategorias(
    categorias: List<Categoria>,
    activa: Long?,
    onSeleccionar: (Long?) -> Unit,
    onEditar: (() -> Unit)? = null
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        item {
            FilterChip(
                selected = activa == null,
                onClick = { onSeleccionar(null) },
                label = { Text("Todo") }
            )
        }
        items(categorias, key = { it.id }) { c ->
            FilterChip(
                selected = activa == c.id,
                onClick = { onSeleccionar(c.id) },
                label = { Text("${c.icono} ${c.nombre}") }
            )
        }
        if (onEditar != null) {
            item {
                AssistChip(
                    onClick = onEditar,
                    label = { Text("Editar") }
                )
            }
        }
    }
}

/** Rejilla de productos que se adapta al ancho disponible. */
@Composable
fun RejillaProductos(
    productos: List<Producto>,
    anchoMinimo: androidx.compose.ui.unit.Dp,
    unidadesDe: (Long) -> Double,
    onClick: (Producto) -> Unit,
    modifier: Modifier = Modifier,
    contenidoVacio: @Composable () -> Unit = {}
) {
    if (productos.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { contenidoVacio() }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = anchoMinimo),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier
        ) {
            items(productos, key = { it.id }) { p ->
                TarjetaProducto(p, unidadesDe(p.id), anchoMinimo, onClick = { onClick(p) })
            }
        }
    }
}

/** Cabecera de la pantalla de venta: modo, mesa o cliente y acciones. */
@Composable
fun CabeceraVenta(
    titulo: String,
    subtitulo: String,
    onAtras: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onAtras != null) {
                TextButton(onClick = onAtras) { Text("‹ Atrás") }
                Spacer(Modifier.width(4.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                if (subtitulo.isNotBlank())
                    Text(subtitulo, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            acciones()
        }
    }
}

/** Bloque de importe alineado para los resúmenes de totales. */
@Composable
fun LineaImporte(etiqueta: String, valor: String, destacado: Boolean = false, color: Color? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            etiqueta,
            fontSize = if (destacado) 16.sp else 13.sp,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
            color = color ?: MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            valor,
            fontSize = if (destacado) 20.sp else 13.sp,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Medium,
            color = color ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Pastilla cuadrada de cantidad rápida. */
@Composable
fun TeclaCantidad(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(texto, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}
