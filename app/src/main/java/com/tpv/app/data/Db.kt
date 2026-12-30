package com.tpv.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update

/* ---------------- Entidades ---------------- */

@Entity(tableName = "productos")
data class Producto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val precio: Double,          // precio de venta con IVA incluido
    val iva: Int = 21,           // 21, 10, 4 o 0
    val codigoBarras: String = "",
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

@Entity(tableName = "facturas")
data class Factura(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val numero: String,             // p. ej. 2026-0001
    val serie: String = "A",
    val fecha: Long,                // epoch millis
    val clienteId: Long?,           // null = factura simplificada (ticket)
    val clienteNombre: String = "",
    val clienteNif: String = "",
    val clienteDireccion: String = "",
    val clienteEmail: String = "",
    val baseTotal: Double = 0.0,
    val ivaTotal: Double = 0.0,
    val total: Double = 0.0,
    val formaPago: String = "Efectivo",
    val estado: String = "EMITIDA", // EMITIDA | ANULADA
    val anuladaPor: String = "",
    val pdfPath: String = ""
)

@Entity(tableName = "lineas")
data class LineaFactura(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val facturaId: Long,
    val concepto: String,
    val cantidad: Double,
    val precioUnitario: Double,     // con IVA incluido
    val iva: Int,
    val importe: Double             // cantidad * precioUnitario (con IVA)
)

/* ---------------- DAOs ---------------- */

@Dao
interface TpvDao {
    // Productos
    @Query("SELECT * FROM productos WHERE activo = 1 ORDER BY nombre COLLATE NOCASE")
    suspend fun productos(): List<Producto>

    @Insert
    suspend fun insertarProducto(p: Producto): Long

    @Update
    suspend fun actualizarProducto(p: Producto)

    @Query("UPDATE productos SET activo = 0 WHERE id = :id")
    suspend fun desactivarProducto(id: Long)

    // Clientes
    @Query("SELECT * FROM clientes ORDER BY nombre COLLATE NOCASE")
    suspend fun clientes(): List<Cliente>

    @Insert
    suspend fun insertarCliente(c: Cliente): Long

    @Update
    suspend fun actualizarCliente(c: Cliente)

    @Query("DELETE FROM clientes WHERE id = :id")
    suspend fun borrarCliente(id: Long)

    // Facturas
    @Query("SELECT * FROM facturas ORDER BY fecha DESC")
    suspend fun facturas(): List<Factura>

    @Query("SELECT * FROM facturas WHERE id = :id")
    suspend fun factura(id: Long): Factura?

    @Insert
    suspend fun insertarFactura(f: Factura): Long

    @Update
    suspend fun actualizarFactura(f: Factura)

    @Insert
    suspend fun insertarLineas(l: List<LineaFactura>)

    @Query("SELECT * FROM lineas WHERE facturaId = :id ORDER BY id")
    suspend fun lineas(id: Long): List<LineaFactura>

    /** Último número de una serie concreta, para la numeración correlativa. */
    @Query("SELECT numero FROM facturas WHERE serie = :serie AND numero LIKE :prefijo || '%' ORDER BY numero DESC LIMIT 1")
    suspend fun ultimoNumero(serie: String, prefijo: String): String?

    @Query("SELECT COUNT(*) FROM facturas WHERE serie = :serie AND estado = 'EMITIDA' AND numero LIKE :prefijo || '%'")
    suspend fun contarEmitidas(serie: String, prefijo: String): Int
}

/* ---------------- Base de datos ---------------- */

@Database(
    entities = [Producto::class, Cliente::class, Factura::class, LineaFactura::class],
    version = 1,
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
                ).build().also { instancia = it }
            }
    }
}
