package com.tpv.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore(name = "ajustes")

data class Ajustes(
    /* Identidad */
    val emisorNombre: String = "",
    val emisorNif: String = "",
    val emisorDireccion: String = "",
    val emisorCp: String = "",
    val emisorCiudad: String = "",
    val emisorProvincia: String = "",
    val emisorTelefono: String = "",
    val emisorEmail: String = "",
    val emisorWeb: String = "",

    /* Modo de trabajo — se conserva hasta que el usuario lo cambie */
    val modo: String = "TIENDA",                 // TIENDA | RESTAURANTE

    /* Documento */
    val regimen: String = "autonomo",
    val cabecera: String = "",
    val pie: String = "Gracias por su compra",
    val logoUri: String = "",
    val serie: String = "A",
    val prefijoQr: String = "https://www2.agenciatributaria.gob.es/wlpl/TIKE-CONT/ValidarQR",
    val ivaPorDefecto: Int = 21,

    /* Vigilancia de stock */
    val controlStock: Boolean = false,
    val stockBajoAviso: Int = 5,

    /* Plantilla */
    val plantilla: String = "A4",                // A4 | TERMICA_80 | TERMICA_58
    val anchoTermicaMm: Int = 80,
    val anchoFuenteTermica: Int = 1,
    val imprimirAutomatico: Boolean = false,

    /* Tarjeta (opcional, solo si se cumplen los requisitos que muestra ajustes) */
    val tpvvActivo: Boolean = false,
    val tpvvNombre: String = "",
    val tpvvNumero: String = "",
    val tpvvEntidad: String = "",
    val tpvvAcquirer: String = "",
    val tpvvComercio: String = "",
    val tpvvTerminal: String = "",

    val primerArranqueHecho: Boolean = false
)

object AjustesRepo {

    private val nombre = stringPreferencesKey("emisorNombre")
    private val nif = stringPreferencesKey("emisorNif")
    private val direccion = stringPreferencesKey("emisorDireccion")
    private val cp = stringPreferencesKey("emisorCp")
    private val ciudad = stringPreferencesKey("emisorCiudad")
    private val provincia = stringPreferencesKey("emisorProvincia")
    private val telefono = stringPreferencesKey("emisorTelefono")
    private val email = stringPreferencesKey("emisorEmail")
    private val web = stringPreferencesKey("emisorWeb")
    private val modo = stringPreferencesKey("modo")
    private val regimen = stringPreferencesKey("regimen")
    private val cabecera = stringPreferencesKey("cabecera")
    private val pie = stringPreferencesKey("pie")
    private val logo = stringPreferencesKey("logoUri")
    private val serie = stringPreferencesKey("serie")
    private val prefijoQr = stringPreferencesKey("prefijoQr")
    private val ivaDef = stringPreferencesKey("ivaPorDefecto")
    private val controlStock = stringPreferencesKey("controlStock")
    private val stockAviso = stringPreferencesKey("stockBajoAviso")
    private val plantilla = stringPreferencesKey("plantilla")
    private val anchoTermica = stringPreferencesKey("anchoTermicaMm")
    private val anchoFuente = stringPreferencesKey("anchoFuenteTermica")
    private val imprimirAuto = stringPreferencesKey("imprimirAutomatico")
    private val tpvvActivo = stringPreferencesKey("tpvvActivo")
    private val tpvvNombre = stringPreferencesKey("tpvvNombre")
    private val tpvvNumero = stringPreferencesKey("tpvvNumero")
    private val tpvvEntidad = stringPreferencesKey("tpvvEntidad")
    private val tpvvAcquirer = stringPreferencesKey("tpvvAcquirer")
    private val tpvvComercio = stringPreferencesKey("tpvvComercio")
    private val tpvvTerminal = stringPreferencesKey("tpvvTerminal")
    private val init = stringPreferencesKey("primerArranqueHecho")

    fun flujo(context: Context): Flow<Ajustes> = context.ds.data.map { p ->
        Ajustes(
            emisorNombre = p[nombre] ?: "",
            emisorNif = p[nif] ?: "",
            emisorDireccion = p[direccion] ?: "",
            emisorCp = p[cp] ?: "",
            emisorCiudad = p[ciudad] ?: "",
            emisorProvincia = p[provincia] ?: "",
            emisorTelefono = p[telefono] ?: "",
            emisorEmail = p[email] ?: "",
            emisorWeb = p[web] ?: "",
            modo = p[modo] ?: "TIENDA",
            regimen = p[regimen] ?: "autonomo",
            cabecera = p[cabecera] ?: "",
            pie = p[pie] ?: "Gracias por su compra",
            logoUri = p[logo] ?: "",
            serie = p[serie] ?: "A",
            prefijoQr = p[prefijoQr] ?: "https://www2.agenciatributaria.gob.es/wlpl/TIKE-CONT/ValidarQR",
            ivaPorDefecto = (p[ivaDef] ?: "21").toIntOrNull() ?: 21,
            controlStock = (p[controlStock] ?: "false").toBoolean(),
            stockBajoAviso = (p[stockAviso] ?: "5").toIntOrNull() ?: 5,
            plantilla = p[plantilla] ?: "A4",
            anchoTermicaMm = (p[anchoTermica] ?: "80").toIntOrNull() ?: 80,
            anchoFuenteTermica = (p[anchoFuente] ?: "1").toIntOrNull() ?: 1,
            imprimirAutomatico = (p[imprimirAuto] ?: "false").toBoolean(),
            tpvvActivo = (p[tpvvActivo] ?: "false").toBoolean(),
            tpvvNombre = p[tpvvNombre] ?: "",
            tpvvNumero = p[tpvvNumero] ?: "",
            tpvvEntidad = p[tpvvEntidad] ?: "",
            tpvvAcquirer = p[tpvvAcquirer] ?: "",
            tpvvComercio = p[tpvvComercio] ?: "",
            tpvvTerminal = p[tpvvTerminal] ?: "",
            primerArranqueHecho = (p[init] ?: "false").toBoolean()
        )
    }

    suspend fun guardar(context: Context, a: Ajustes) {
        context.ds.edit { p ->
            p[nombre] = a.emisorNombre
            p[nif] = a.emisorNif
            p[direccion] = a.emisorDireccion
            p[cp] = a.emisorCp
            p[ciudad] = a.emisorCiudad
            p[provincia] = a.emisorProvincia
            p[telefono] = a.emisorTelefono
            p[email] = a.emisorEmail
            p[web] = a.emisorWeb
            p[modo] = a.modo
            p[regimen] = a.regimen
            p[cabecera] = a.cabecera
            p[pie] = a.pie
            p[logo] = a.logoUri
            p[serie] = a.serie
            p[prefijoQr] = a.prefijoQr
            p[ivaDef] = a.ivaPorDefecto.toString()
            p[controlStock] = a.controlStock.toString()
            p[stockAviso] = a.stockBajoAviso.toString()
            p[plantilla] = a.plantilla
            p[anchoTermica] = a.anchoTermicaMm.toString()
            p[anchoFuente] = a.anchoFuenteTermica.toString()
            p[imprimirAuto] = a.imprimirAutomatico.toString()
            p[tpvvActivo] = a.tpvvActivo.toString()
            p[tpvvNombre] = a.tpvvNombre
            p[tpvvNumero] = a.tpvvNumero
            p[tpvvEntidad] = a.tpvvEntidad
            p[tpvvAcquirer] = a.tpvvAcquirer
            p[tpvvComercio] = a.tpvvComercio
            p[tpvvTerminal] = a.tpvvTerminal
            p[init] = a.primerArranqueHecho.toString()
        }
    }
}
