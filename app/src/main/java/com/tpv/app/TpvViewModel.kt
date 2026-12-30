package com.tpv.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tpv.app.data.Ajustes
import com.tpv.app.data.AjustesRepo
import com.tpv.app.data.Cliente
import com.tpv.app.data.Factura
import com.tpv.app.data.LineaFactura
import com.tpv.app.data.Producto
import com.tpv.app.data.TpvDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Una línea del ticket en curso. */
data class LineaCarrito(
    val productoId: Long?,
    val concepto: String,
    val cantidad: Double,
    val precioConIva: Double,
    val iva: Int
) {
    val importe: Double get() = redondear(cantidad * precioConIva)
}

fun redondear(v: Double): Double = Math.round(v * 100.0) / 100.0

class TpvViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = TpvDatabase.obtener(app).dao()

    var ajustes by mutableStateOf(Ajustes())
        private set

    val productos = mutableStateListOf<Producto>()
    val clientes = mutableStateListOf<Cliente>()
    val facturas = mutableStateListOf<Factura>()
    val lineasGuardadas = mutableStateListOf<LineaFactura>()

    val carrito = mutableStateListOf<LineaCarrito>()
    var clienteSeleccionado by mutableStateOf<Cliente?>(null)
    var formaPago by mutableStateOf("Efectivo")
    var mensaje by mutableStateOf<String?>(null)

    var facturaAbierta by mutableStateOf<Factura?>(null)

    init {
        viewModelScope.launch {
            AjustesRepo.flujo(getApplication()).collectLatest { a -> ajustes = a }
        }
        refrescarTodo()
    }

    fun refrescarTodo() {
        viewModelScope.launch {
            productos.clear(); productos.addAll(dao.productos())
            clientes.clear(); clientes.addAll(dao.clientes())
            facturas.clear(); facturas.addAll(dao.facturas())
        }
    }

    /* ---------- Ajustes ---------- */

    fun guardarAjustes(a: Ajustes) {
        viewModelScope.launch {
            AjustesRepo.guardar(getApplication(), a.copy(primerArranqueHecho = true))
            mensaje = "Ajustes guardados"
        }
    }

    /* ---------- Productos ---------- */

    fun guardarProducto(p: Producto) {
        viewModelScope.launch {
            if (p.id == 0L) dao.insertarProducto(p) else dao.actualizarProducto(p)
            refrescarTodo()
            mensaje = "Producto guardado"
        }
    }

    fun borrarProducto(p: Producto) {
        viewModelScope.launch {
            dao.desactivarProducto(p.id)
            refrescarTodo()
            mensaje = "Producto desactivado"
        }
    }

    /* ---------- Clientes ---------- */

    fun guardarCliente(c: Cliente) {
        viewModelScope.launch {
            if (c.id == 0L) dao.insertarCliente(c) else dao.actualizarCliente(c)
            refrescarTodo()
            mensaje = "Cliente guardado"
        }
    }

    fun borrarCliente(c: Cliente) {
        viewModelScope.launch {
            dao.borrarCliente(c.id)
            if (clienteSeleccionado?.id == c.id) clienteSeleccionado = null
            refrescarTodo()
            mensaje = "Cliente eliminado"
        }
    }

    /* ---------- Carrito ---------- */

    fun anadirAlCarrito(p: Producto) {
        val i = carrito.indexOfFirst { it.productoId == p.id }
        if (i >= 0) {
            carrito[i] = carrito[i].copy(cantidad = carrito[i].cantidad + 1)
        } else {
            carrito.add(LineaCarrito(p.id, p.nombre, 1.0, p.precio, p.iva))
        }
    }

    fun anadirLibre(concepto: String, cantidad: Double, precio: Double, iva: Int) {
        carrito.add(LineaCarrito(null, concepto, cantidad, precio, iva))
    }

    fun cambiarCantidad(indice: Int, cantidad: Double) {
        if (indice !in carrito.indices) return
        if (cantidad <= 0) carrito.removeAt(indice)
        else carrito[indice] = carrito[indice].copy(cantidad = cantidad)
    }

    fun quitarLinea(indice: Int) {
        if (indice in carrito.indices) carrito.removeAt(indice)
    }

    fun vaciarCarrito() {
        carrito.clear()
        clienteSeleccionado = null
        formaPago = "Efectivo"
    }

    /** Desglose por tipo de IVA calculado desde el total con IVA incluido. */
    fun desglose(): Triple<Map<Int, Pair<Double, Double>>, Double, Double> {
        val porTipo = mutableMapOf<Int, Pair<Double, Double>>()
        var baseTotal = 0.0
        var ivaTotal = 0.0
        carrito.groupBy { it.iva }.forEach { (tipo, lineas) ->
            val totalConIva = redondear(lineas.sumOf { it.importe })
            val base = redondear(totalConIva / (1.0 + tipo / 100.0))
            val cuota = redondear(totalConIva - base)
            porTipo[tipo] = base to cuota
            baseTotal += base
            ivaTotal += cuota
        }
        baseTotal = redondear(baseTotal)
        ivaTotal = redondear(ivaTotal)
        return Triple(porTipo, baseTotal, ivaTotal)
    }

    fun totalCarrito(): Double = redondear(carrito.sumOf { it.importe })

    /* ---------- Emisión ---------- */

    /** Devuelve el id de la factura creada, o null si el carrito está vacío. */
    fun emitir(onListo: (Long) -> Unit) {
        if (carrito.isEmpty()) {
            mensaje = "El ticket está vacío"
            return
        }
        viewModelScope.launch {
            val a = ajustes
            val anio = Calendar.getInstance().get(Calendar.YEAR)
            val prefijo = "$anio-"
            val ultimo = dao.ultimoNumero(a.serie, prefijo)
            val siguiente = if (ultimo == null) 1 else {
                (ultimo.removePrefix(prefijo).toIntOrNull() ?: 0) + 1
            }
            val numero = prefijo + siguiente.toString().padStart(4, '0')

            val (_, baseTotal, ivaTotal) = desglose()
            val total = totalCarrito()
            val cli = clienteSeleccionado

            val f = Factura(
                numero = numero,
                serie = a.serie,
                fecha = System.currentTimeMillis(),
                clienteId = cli?.id,
                clienteNombre = cli?.nombre ?: "",
                clienteNif = cli?.nif ?: "",
                clienteDireccion = listOfNotNull(
                    cli?.direccion?.takeIf { it.isNotBlank() },
                    cli?.cp?.takeIf { it.isNotBlank() },
                    cli?.ciudad?.takeIf { it.isNotBlank() },
                    cli?.provincia?.takeIf { it.isNotBlank() }
                ).joinToString(", "),
                clienteEmail = cli?.email ?: "",
                baseTotal = baseTotal,
                ivaTotal = ivaTotal,
                total = total,
                formaPago = formaPago,
                estado = "EMITIDA"
            )
            val id = dao.insertarFactura(f)
            dao.insertarLineas(
                carrito.map {
                    LineaFactura(
                        facturaId = id,
                        concepto = it.concepto,
                        cantidad = it.cantidad,
                        precioUnitario = it.precioConIva,
                        iva = it.iva,
                        importe = it.importe
                    )
                }
            )

            val creada = dao.factura(id)!!
            val ruta = withContext(Dispatchers.IO) {
                PdfFactura.generar(getApplication(), a, creada, dao.lineas(id))
            }
            if (ruta != null) {
                dao.actualizarFactura(creada.copy(pdfPath = ruta))
            }

            vaciarCarrito()
            refrescarTodo()
            mensaje = "Factura $numero emitida"
            onListo(id)
        }
    }

    /** Anula una factura: se conserva el registro y se marca como ANULADA. */
    fun anular(f: Factura) {
        viewModelScope.launch {
            val anio = Calendar.getInstance().get(Calendar.YEAR)
            val prefijo = "$anio-"
            val ultimo = dao.ultimoNumero(f.serie, prefijo)
            val siguiente = (ultimo?.removePrefix(prefijo)?.toIntOrNull() ?: 0) + 1
            val numeroAnulacion = prefijo + siguiente.toString().padStart(4, '0')

            dao.actualizarFactura(f.copy(estado = "ANULADA", anuladaPor = numeroAnulacion))
            refrescarTodo()
            mensaje = "Factura anulada con el número $numeroAnulacion"
        }
    }

    fun abrirFactura(f: Factura) {
        viewModelScope.launch {
            facturaAbierta = f
            lineasGuardadas.clear()
            lineasGuardadas.addAll(dao.lineas(f.id))
        }
    }

    fun cerrarFactura() {
        facturaAbierta = null
        lineasGuardadas.clear()
    }

    fun rutaPdf(f: Factura, onListo: (String?) -> Unit) {
        viewModelScope.launch {
            val a = ajustes
            val lineas = dao.lineas(f.id)
            val ruta = withContext(Dispatchers.IO) { PdfFactura.generar(getApplication(), a, f, lineas) }
            if (ruta != null) dao.actualizarFactura(f.copy(pdfPath = ruta))
            onListo(ruta)
        }
    }

    fun formatearFecha(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "ES")).format(Date(millis))

    fun formatearFechaCorta(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy", Locale("es", "ES")).format(Date(millis))

    fun eur(v: Double): String = String.format(Locale("es", "ES"), "%.2f €", v)
}
