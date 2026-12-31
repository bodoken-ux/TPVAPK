package com.tpv.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update

/* ---------------- Entidades ---------------- */

@Entity(tableName = "categorias")
data class Categoria(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val icono: String = "🍽️",
    val orden: Int = 0,
    val color: Long = 0xFF0F172A
)

@Entity(tableName = "productos")
data class Producto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val precio: Double,
    val iva: Int = 21,
    val codigoBarras: String = "",
    val categoriaId: Long? = null,
    val activo: Boolean = true
)

@Entity(tableName = "clientes")
data class Cliente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val nif: String = "",
    val direccion: String = "",
    val cp: String = "",
    val ciudad: String = "",
    val provincia: String = "",
    val pais: String = "España",
    val email: String = "",
    val telefono: String = ""
)

/** Mesa o cuenta abierta en modo restaurante. */
@Entity(tableName = "mesas")
data class Mesa(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val zona: String = "Salón",
    val comensales: Int = 2,
    val abierta: Boolean = false,
    val creada: Long = System.currentTimeMillis()
)

@Entity(tableName = "facturas")
data class Factura(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val numero: String,
    val serie: String = "A",
    val fecha: Long,
    val clienteId: Long?,
    val clienteNombre: String = "",
    val clienteNif: String = "",
    val clienteDireccion: String = "",
    val clienteEmail: String = "",
    val baseTotal: Double = 0.0,
    val descuento: Double = 0.0,
    val ivaTotal: Double = 0.0,
    val total: Double = 0.0,
    val formaPago: String = "Efectivo",
    val estado: String = "EMITIDA",
    val anuladaPor: String = "",
    val modo: String = "TIENDA",
    val mesaNombre: String = "",
    val pdfPath: String = ""
)

@Entity(
    tableName = "lineas",
    foreignKeys = [
        ForeignKey(
            entity = Factura::class,
            parentColumns = ["id"],
            childColumns = ["facturaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("facturaId")]
)
data class LineaFactura(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val facturaId: Long,
    val nombre: String,
    val cantidad: Double,
    val precioConIva: Double,
    val iva: Int,
    val descuento: Double = 0.0,
    val importe: Double
)

/** Consumo pendiente de una mesa abierta. */
@Entity(tableName = "consumos")
data class Consumo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mesaId: Long,
    val nombre: String,
    val cantidad: Double,
    val precioConIva: Double,
    val iva: Int,
    val descuento: Double = 0.0,
    val enviado: Boolean = false,
    val creado: Long = System.currentTimeMillis()
)

/* ---------------- DAO ---------------- */

@Dao
interface TpvDao {

    /* Categorías */
    @Query("SELECT * FROM categorias ORDER BY orden, nombre COLLATE NOCASE")
    suspend fun categorias(): List<Categoria>

    @Insert
    suspend fun insertarCategoria(c: Categoria): Long

    @Update
    suspend fun actualizarCategoria(c: Categoria)

    @Query("DELETE FROM categorias WHERE id = :id")
    suspend fun borrarCategoria(id: Long)

    @Query("UPDATE productos SET categoriaId = NULL WHERE categoriaId = :id")
    suspend fun desasignarCategoria(id: Long)

    /* Productos */
    @Query("SELECT * FROM productos WHERE activo = 1 ORDER BY nombre COLLATE NOCASE")
    suspend fun productos(): List<Producto>

    @Query("SELECT * FROM productos WHERE codigoBarras = :codigo AND activo = 1 LIMIT 1")
    suspend fun productoPorCodigo(codigo: String): Producto?

    @Insert
    suspend fun insertarProducto(p: Producto): Long

    @Update
    suspend fun actualizarProducto(p: Producto)

    @Query("UPDATE productos SET activo = 0 WHERE id = :id")
    suspend fun desactivarProducto(id: Long)

    /* Clientes */
    @Query("SELECT * FROM clientes ORDER BY nombre COLLATE NOCASE")
    suspend fun clientes(): List<Cliente>

    @Insert
    suspend fun insertarCliente(c: Cliente): Long

    @Update
    suspend fun actualizarCliente(c: Cliente)

    @Query("DELETE FROM clientes WHERE id = :id")
    suspend fun borrarCliente(id: Long)

    /* Mesas */
    @Query("SELECT * FROM mesas ORDER BY zona, nombre COLLATE NOCASE")
    suspend fun mesas(): List<Mesa>

    @Query("SELECT * FROM mesas WHERE id = :id")
    suspend fun mesa(id: Long): Mesa?

    @Insert
    suspend fun insertarMesa(m: Mesa): Long

    @Update
    suspend fun actualizarMesa(m: Mesa)

    @Query("DELETE FROM mesas WHERE id = :id")
    suspend fun borrarMesa(id: Long)

    @Query("SELECT COUNT(*) FROM consumos WHERE mesaId = :id")
    suspend fun contarConsumos(id: Long): Int

    /* Consumos */
    @Query("SELECT * FROM consumos WHERE mesaId = :mesaId ORDER BY creado")
    suspend fun consumos(mesaId: Long): List<Consumo>

    @Insert
    suspend fun insertarConsumo(c: Consumo): Long

    @Query("UPDATE consumos SET cantidad = :cantidad WHERE id = :id")
    suspend fun actualizarCantidadConsumo(id: Long, cantidad: Double)

    @Query("DELETE FROM consumos WHERE id = :id")
    suspend fun borrarConsumo(id: Long)

    @Query("UPDATE consumos SET enviado = 1 WHERE mesaId = :id")
    suspend fun marcarEnviados(id: Long)

    @Query("SELECT IFNULL(SUM(importeSinDescuento * (1 - descuento / 100.0)), 0) FROM (SELECT cantidad * precioConIva AS importeSinDescuento, descuento FROM consumos WHERE mesaId = :id)")
    suspend fun totalMesa(id: Long): Double

    /* Facturas */
    @Query("SELECT * FROM facturas ORDER BY fecha DESC")
    suspend fun facturas(): List<Factura>

    @Query("SELECT * FROM facturas WHERE id = :id")
    suspend fun factura(id: Long): Factura?

    @Insert
    suspend fun insertarFactura(f: Factura): Long

    @Update
    suspend fun actualizarFactura(f: Factura)

    @Query("DELETE FROM facturas WHERE id = :id")
    suspend fun borrarFactura(id: Long)

    @Insert
    suspend fun insertarLineas(l: List<LineaFactura>)

    @Query("SELECT * FROM lineas WHERE facturaId = :id ORDER BY id")
    suspend fun lineas(id: Long): List<LineaFactura>

    @Query("SELECT numero FROM facturas WHERE serie = :serie AND numero LIKE :prefijo || '%' ORDER BY numero DESC LIMIT 1")
    suspend fun ultimoNumero(serie: String, prefijo: String): String?

    @Query("SELECT COUNT(*) FROM facturas WHERE fecha >= :desde AND fecha < :hasta AND estado = 'EMITIDA'")
    suspend fun numeroTickets(desde: Long, hasta: Long): Int

    @Query("SELECT IFNULL(SUM(total), 0) FROM facturas WHERE fecha >= :desde AND fecha < :hasta AND estado = 'EMITIDA'")
    suspend fun totalVentas(desde: Long, hasta: Long): Double

    @Query("SELECT IFNULL(SUM(ivaTotal), 0) FROM facturas WHERE fecha >= :desde AND fecha < :hasta AND estado = 'EMITIDA'")
    suspend fun totalIva(desde: Long, hasta: Long): Double

    @Query("SELECT IFNULL(SUM(descuento), 0) FROM facturas WHERE fecha >= :desde AND fecha < :hasta AND estado = 'EMITIDA'")
    suspend fun totalDescuentos(desde: Long, hasta: Long): Double

    @Query("SELECT COUNT(DISTINCT serie || '-' || numero) FROM facturas")
    suspend fun totalFacturas(): Int
}

/* ---------------- Base de datos ---------------- */

@Database(
    entities = [
        Producto::class, Categoria::class, Cliente::class,
        Factura::class, LineaFactura::class, Mesa::class, Consumo::class
    ],
    version = 2,
    exportSchema = false
)
abstract class TpvDatabase : RoomDatabase() {
    abstract fun dao(): TpvDao

    companion object {
        @Volatile private var instancia: TpvDatabase? = null

        fun obtener(context: Context): TpvDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    TpvDatabase::class.java,
                    "tpv.db"
                )
                    // Al actualizar desde la versión anterior se conservan productos,
                    // clientes y facturas; las tablas nuevas se crean solas.
                    .fallbackToDestructiveMigration(onDestructiveMigration = { }, dropAllTables = false)
                    .build().also { instancia = it }
            }
    }
}
