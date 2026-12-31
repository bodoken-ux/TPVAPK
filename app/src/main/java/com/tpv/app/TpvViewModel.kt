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
import com.tpv.app.data.Categoria
import com.tpv.app.data.Cliente
import com.tpv.app.data.Consumo
import com.tpv.app.data.Factura
import com.tpv.app.data.LineaFactura
import com.tpv.app.data.Mesa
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

fun redondear(v: Double): Double = Math.round(v * 100.0) / 100.0

data class LineaCarrito(
    val productoId: Long?,
    val nombre: String,
    val cantidad: Double,
    val precioConIva: Double,
    val iva: Int,
    val descuento: Double = 0.0
) {
    val importe: Double get() = redondear(cantidad * precioConIva * (1 - descuento / 100.0))
}

class TpvViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = TpvDatabase.obtener(app).dao()

    var ajustes by mutableStateOf(Ajustes())
        private set

    val categorias = mutableStateListOf<Categoria>()
    val productos = mutableStateListOf<Producto>()
    val clientes = mutableStateListOf<Cliente>()
    val facturas = mutableStateListOf<Factura>()
    val mesas = mutableStateListOf<Mesa>()
    val lineasGuardadas = mutableStateListOf<LineaFactura>()
    val consumosMesa = mutableStateListOf<Consumo>()

    val carrito = mutableStateListOf<LineaCarrito>()
    var categoriaActiva by mutableStateOf<Long?>(null)
    var clienteSeleccionado by mutableStateOf<Cliente?>(null)
    var mesaActiva by mutableStateOf<Mesa?>(null)
    var formaPago by mutableStateOf("Efectivo")
    var descuentoTicket by mutableStateOf(0.0)
    var propina by mutableStateOf(0.0)
    var efectivoEntregado by mutableStateOf("")
    var buscar by mutableStateOf("")
    var mensaje by mutableStateOf<String?>(null)
    var facturaAbierta by mutableStateOf<Factura?>(null)

    /* Navegación interna: una vez elegida la mesa, la venta ocupa la pantalla entera. */
    var vendiendoMesa by mutableStateOf(false)
        private set

    /** Unidades de un producto ya presentes en el ticket abierto. */
    fun unidadesEnTicket(productoId: Long): Double =
        carrito.filter { it.productoId == productoId }.sumOf { it.cantidad }

    init {
        viewModelScope.launch {
            AjustesRepo.flujo(getApplication()).collectLatest { a -> ajustes = a }
        }
        refrescarTodo()
    }

    fun refrescarTodo() {
        viewModelScope.launch {
            categorias.clear(); categorias.addAll(dao.categorias())
            productos.clear(); productos.addAll(dao.productos())
            clientes.clear(); clientes.addAll(dao.clientes())
            facturas.clear(); facturas.addAll(dao.facturas())
            mesas.clear(); mesas.addAll(dao.mesas())
        }
    }

    /* ---------------- Ajustes ---------------- */

    fun guardarAjustes(a: Ajustes) {
        viewModelScope.launch {
            AjustesRepo.guardar(getApplication(), a.copy(primerArranqueHecho = true))
            mensaje = "Ajustes guardados"
        }
    }

    fun cambiarModo(m: String) {
        viewModelScope.launch {
            AjustesRepo.guardar(getApplication(), ajustes.copy(modo = m, primerArranqueHecho = true))
            vaciarCarrito()
            mesaActiva = null
            vendiendoMesa = false
            mensaje = if (m == "RESTAURANTE") "Modo restaurante activado" else "Modo tienda activado"
        }
    }

    /* ---------------- Categorías ---------------- */

    fun guardarCategoria(c: Categoria) {
        viewModelScope.launch {
            if (c.id == 0L) dao.insertarCategoria(c) else dao.actualizarCategoria(c)
            refrescarTodo()
        }
    }

    fun borrarCategoria(c: Categoria) {
        viewModelScope.launch {
            if (c.id == categoriaActiva) categoriaActiva = null
            dao.desasignarCategoria(c.id)
            dao.borrarCategoria(c.id)
            refrescarTodo()
        }
    }

    /* ---------------- Productos ---------------- */

    fun guardarProducto(p: Producto) {
        viewModelScope.launch {
            if (p.id == 0L) dao.insertarProducto(p) else dao.actualizarProducto(p)
            refrescarTodo()
        }
    }

    fun borrarProducto(p: Producto) {
        viewModelScope.launch {
            dao.desactivarProducto(p.id)
            refrescarTodo()
        }
    }

    /* ---------------- Clientes ---------------- */

    fun guardarCliente(c: Cliente) {
        viewModelScope.launch {
            if (c.id == 0L) dao.insertarCliente(c) else dao.actualizarCliente(c)
            refrescarTodo()
        }
    }

    fun borrarCliente(c: Cliente) {
        viewModelScope.launch {
            dao.borrarCliente(c.id)
            if (clienteSeleccionado?.id == c.id) clienteSeleccionado = null
            refrescarTodo()
        }
    }

    /* ---------------- Carrito ---------------- */

    fun anadirAlCarrito(p: Producto) {
        val i = carrito.indexOfFirst { it.productoId == p.id }
        if (i >= 0) carrito[i] = carrito[i].copy(cantidad = carrito[i].cantidad + 1)
        else carrito.add(LineaCarrito(p.id, p.nombre, 1.0, p.precio, p.iva))
    }

    fun anadirLibre(nombre: String, cantidad: Double, precio: Double, iva: Int, descuento: Double = 0.0) {
        carrito.add(LineaCarrito(null, nombre, cantidad, precio, iva, descuento))
    }

    fun cambiarCantidad(indice: Int, cantidad: Double) {
        if (indice !in carrito.indices) return
        if (cantidad <= 0) carrito.removeAt(indice)
        else carrito[indice] = carrito[indice].copy(cantidad = cantidad)
    }

    fun aplicarDescuentoLinea(indice: Int, descuento: Double) {
        if (indice in carrito.indices)
            carrito[indice] = carrito[indice].copy(descuento = descuento.coerceIn(0.0, 100.0))
    }

    fun quitarLinea(indice: Int) {
        if (indice in carrito.indices) carrito.removeAt(indice)
    }

    fun vaciarCarrito() {
        carrito.clear()
        clienteSeleccionado = null
        formaPago = "Efectivo"
        descuentoTicket = 0.0
        propina = 0.0
        efectivoEntregado = ""
        buscar = ""
    }

    /* ---------------- Importes ---------------- */

    fun brutoCarrito(): Double = redondear(carrito.sumOf { it.importe })

    /** Base por tipo de IVA calculada sobre el importe ya descontado. */
    fun desglose(): Triple<Map<Int, Pair<Double, Double>>, Double, Double> {
        val porTipo = mutableMapOf<Int, Pair<Double, Double>>()
        var baseTotal = 0.0
        var ivaTotal = 0.0
        carrito.groupBy { it.iva }.forEach { (tipo, lineas) ->
            val conIva = redondear(lineas.sumOf { it.importe })
            val base = redondear(conIva / (1.0 + tipo / 100.0))
            val cuota = redondear(conIva - base)
            porTipo[tipo] = base to cuota
            baseTotal += base
            ivaTotal += cuota
        }
        return Triple(porTipo, redondear(baseTotal), redondear(ivaTotal))
    }

    fun descuentoTicketImporte(): Double = redondear(brutoCarrito() * descuentoTicket / 100.0)

    fun totalCarrito(): Double = redondear(brutoCarrito() - descuentoTicketImporte() + propina)

    fun cambio(): Double {
        val entregado = efectivoEntregado.replace(",", ".").toDoubleOrNull() ?: 0.0
        return redondear(entregado - totalCarrito())
    }

    /* ---------------- Mesas (modo restaurante) ---------------- */

    fun guardarMesa(m: Mesa) {
        viewModelScope.launch {
            if (m.id == 0L) dao.insertarMesa(m) else dao.actualizarMesa(m)
            refrescarTodo()
        }
    }

    /** Crea varias mesas numeradas de una vez, útil al montar el salón. */
    fun crearMesas(zona: String, cantidad: Int) {
        viewModelScope.launch {
            val existentes = dao.mesas().count { it.zona == zona }
            for (i in 1..cantidad) {
                dao.insertarMesa(
                    Mesa(
                        nombre = if (zona == "Barra") "Barra ${existentes + i}"
                        else "Mesa ${existentes + i}",
                        zona = zona,
                        comensales = 2
                    )
                )
            }
            refrescarTodo()
            mensaje = "$cantidad mesas creadas en $zona"
        }
    }

    fun borrarMesa(m: Mesa) {
        viewModelScope.launch {
            // Se borran primero los consumos pendientes para no dejar cuentas huérfanas.
            dao.consumos(m.id).forEach { dao.borrarConsumo(it.id) }
            dao.borrarMesa(m.id)
            if (mesaActiva?.id == m.id) cerrarMesa()
            refrescarTodo()
        }
    }

    fun abrirMesa(m: Mesa) {
        viewModelScope.launch {
            mesaActiva = m
            carrito.clear()
            clienteSeleccionado = null
            descuentoTicket = 0.0
            propina = 0.0
            formaPago = "Efectivo"
            dao.consumos(m.id).forEach {
                carrito.add(LineaCarrito(null, it.nombre, it.cantidad, it.precioConIva, it.iva, it.descuento))
            }
            vendiendoMesa = true
        }
    }

    fun cerrarMesa() {
        mesaActiva = null
        vendiendoMesa = false
        vaciarCarrito()
    }

    /** Marca los consumos actuales como enviados a cocina. */
    fun marcharComanda(onListo: (Int) -> Unit) {
        val m = mesaActiva ?: return
        if (carrito.isEmpty()) { mensaje = "No hay nada que marchar"; return }
        viewModelScope.launch {
            val pendientes = carrito.filter { it.productoId == null || true }.size
            dao.consumos(m.id).forEach { dao.borrarConsumo(it.id) }
            carrito.forEach {
                dao.insertarConsumo(
                    Consumo(
                        mesaId = m.id, nombre = it.nombre, cantidad = it.cantidad,
                        precioConIva = it.precioConIva, iva = it.iva,
                        descuento = it.descuento, enviado = true
                    )
                )
            }
            refrescarTodo()
            mensaje = "Comanda marchada ($pendientes líneas)"
            onListo(pendientes)
        }
    }

    fun guardarConsumosMesa() {
        val m = mesaActiva ?: return
        viewModelScope.launch {
            dao.consumos(m.id).forEach { dao.borrarConsumo(it.id) }
            carrito.forEach {
                dao.insertarConsumo(
                    Consumo(
                        mesaId = m.id, nombre = it.nombre, cantidad = it.cantidad,
                        precioConIva = it.precioConIva, iva = it.iva, descuento = it.descuento
                    )
                )
            }
            refrescarTodo()
        }
    }

    fun totalMesaPendiente(m: Mesa, onListo: (Double) -> Unit) {
        viewModelScope.launch {
            onListo(redondear(dao.totalMesa(m.id)))
        }
    }

    /* ---------------- Emisión ---------------- */

    fun emitir(onListo: (Long) -> Unit) {
        if (carrito.isEmpty()) { mensaje = "El ticket está vacío"; return }
        viewModelScope.launch {
            val a = ajustes
            val anio = Calendar.getInstance().get(Calendar.YEAR)
            val prefijo = "$anio-"
            val ultimo = dao.ultimoNumero(a.serie, prefijo)
            val siguiente = if (ultimo == null) 1
            else (ultimo.removePrefix(prefijo).toIntOrNull() ?: 0) + 1
            val numero = prefijo + siguiente.toString().padStart(4, '0')

            val (_, baseTotal, ivaTotal) = desglose()
            val total = totalCarrito()
            val cli = clienteSeleccionado
            val descuentoLineas = redondear(carrito.sumOf { it.cantidad * it.precioConIva * it.descuento / 100.0 })
            val descuentoTotal = redondear(descuentoLineas + descuentoTicketImporte())
            val mesa = mesaActiva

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
                descuento = descuentoTotal,
                ivaTotal = ivaTotal,
                total = total,
                formaPago = formaPago,
                estado = "EMITIDA",
                modo = a.modo,
                mesaNombre = mesa?.nombre ?: ""
            )
            val id = dao.insertarFactura(f)
            dao.insertarLineas(
                carrito.map {
                    LineaFactura(
                        facturaId = id, nombre = it.nombre, cantidad = it.cantidad,
                        precioConIva = it.precioConIva, iva = it.iva,
                        descuento = it.descuento, importe = it.importe
                    )
                }
            )

            val creada = dao.factura(id)!!
            val ruta = withContext(Dispatchers.IO) {
                PdfFactura.generar(getApplication(), a, creada, dao.lineas(id))
            }
            if (ruta != null) dao.actualizarFactura(creada.copy(pdfPath = ruta))

            // Al cerrar la cuenta, la mesa queda libre y sus consumos se borran.
            if (mesa != null) {
                dao.consumos(mesa.id).forEach { dao.borrarConsumo(it.id) }
                dao.actualizarMesa(mesa.copy(abierta = false))
            }

            mesaActiva = null
            vendiendoMesa = false
            vaciarCarrito()
            refrescarTodo()
            mensaje = "Documento $numero emitido"
            onListo(id)
        }
    }

    fun anular(f: Factura) {
        viewModelScope.launch {
            val anio = Calendar.getInstance().get(Calendar.YEAR)
            val prefijo = "$anio-"
            val ultimo = dao.ultimoNumero(f.serie, prefijo)
            val siguiente = (ultimo?.removePrefix(prefijo)?.toIntOrNull() ?: 0) + 1
            val numeroAnulacion = prefijo + siguiente.toString().padStart(4, '0')
            dao.actualizarFactura(f.copy(estado = "ANULADA", anuladaPor = numeroAnulacion))
            refrescarTodo()
            mensaje = "Anulada con el número $numeroAnulacion"
        }
    }

    fun borrarFactura(f: Factura) {
        viewModelScope.launch {
            dao.borrarFactura(f.id)
            refrescarTodo()
            mensaje = "Documento eliminado del historial"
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

    /* ---------------- Cierre de caja ---------------- */

    data class Cierre(
        val tickets: Int, val total: Double, val iva: Double,
        val descuentos: Double, val porFormaPago: Map<String, Double>
    )

    fun cierreDeHoy(onListo: (Cierre) -> Unit) {
        viewModelScope.launch {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val desde = cal.timeInMillis
            val hasta = desde + 24L * 60 * 60 * 1000
            val hoy = dao.facturas().filter { it.fecha in desde until hasta && it.estado == "EMITIDA" }
            onListo(
                Cierre(
                    tickets = dao.numeroTickets(desde, hasta),
                    total = dao.totalVentas(desde, hasta),
                    iva = dao.totalIva(desde, hasta),
                    descuentos = dao.totalDescuentos(desde, hasta),
                    porFormaPago = hoy.groupBy { it.formaPago }
                        .mapValues { redondear(it.value.sumOf { f -> f.total }) }
                )
            )
        }
    }

    /* ---------------- Utilidades ---------------- */

    fun formatearFecha(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "ES")).format(Date(millis))

    fun formatearFechaCorta(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy", Locale("es", "ES")).format(Date(millis))

    fun eur(v: Double): String = String.format(Locale("es", "ES"), "%.2f €", v)
}
