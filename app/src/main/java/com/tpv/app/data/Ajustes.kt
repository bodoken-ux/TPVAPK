package com.tpv.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore(name = "ajustes")

/** Datos fiscales del emisor y configuración de las plantillas. */
data class Ajustes(
    val emisorNombre: String = "",
    val emisorNif: String = "",
    val emisorDireccion: String = "",
    val emisorCp: String = "",
    val emisorCiudad: String = "",
    val emisorProvincia: String = "",
    val emisorTelefono: String = "",
    val emisorEmail: String = "",
    val emisorWeb: String = "",
    val regimen: String = "autonomo",        // autonomo | sociedad
    val cabecera: String = "",               // línea de cabecera libre
    val pie: String = "Gracias por su compra",
    val logoUri: String = "",
    val serie: String = "A",
    val plantilla: String = "A4",            // A4 | TERMICA_80 | TERMICA_58
    val anchoTermicaMm: Int = 80,
    val anchoFuenteTermica: Int = 1,
    val prefijoQr: String = "https://www2.agenciatributaria.gob.es/wlpl/TIKE-CONT/ValidarQR",
    val ivaPorDefecto: Int = 21,
    val primerArranqueHecho: Boolean = false
)

object AjustesRepo {

    private val K = object {
        val nombre = stringPreferencesKey("emisorNombre")
        val nif = stringPreferencesKey("emisorNif")
        val direccion = stringPreferencesKey("emisorDireccion")
        val cp = stringPreferencesKey("emisorCp")
        val ciudad = stringPreferencesKey("emisorCiudad")
        val provincia = stringPreferencesKey("emisorProvincia")
        val telefono = stringPreferencesKey("emisorTelefono")
        val email = stringPreferencesKey("emisorEmail")
        val web = stringPreferencesKey("emisorWeb")
        val regimen = stringPreferencesKey("regimen")
        val cabecera = stringPreferencesKey("cabecera")
        val pie = stringPreferencesKey("pie")
        val logo = stringPreferencesKey("logoUri")
        val serie = stringPreferencesKey("serie")
        val plantilla = stringPreferencesKey("plantilla")
        val anchoTermica = stringPreferencesKey("anchoTermicaMm")
        val anchoFuente = stringPreferencesKey("anchoFuenteTermica")
        val prefijoQr = stringPreferencesKey("prefijoQr")
        val ivaDef = stringPreferencesKey("ivaPorDefecto")
        val init = stringPreferencesKey("primerArranqueHecho")
    }

    fun flujo(context: Context): Flow<Ajustes> = context.ds.data.map { p ->
        Ajustes(
            emisorNombre = p[K.nombre] ?: "",
            emisorNif = p[K.nif] ?: "",
            emisorDireccion = p[K.direccion] ?: "",
            emisorCp = p[K.cp] ?: "",
            emisorCiudad = p[K.ciudad] ?: "",
            emisorProvincia = p[K.provincia] ?: "",
            emisorTelefono = p[K.telefono] ?: "",
            emisorEmail = p[K.email] ?: "",
            emisorWeb = p[K.web] ?: "",
            regimen = p[K.regimen] ?: "autonomo",
            cabecera = p[K.cabecera] ?: "",
            pie = p[K.pie] ?: "Gracias por su compra",
            logoUri = p[K.logo] ?: "",
            serie = p[K.serie] ?: "A",
            plantilla = p[K.plantilla] ?: "A4",
            anchoTermicaMm = (p[K.anchoTermica] ?: "80").toIntOrNull() ?: 80,
            anchoFuenteTermica = (p[K.anchoFuente] ?: "1").toIntOrNull() ?: 1,
            prefijoQr = p[K.prefijoQr] ?: "https://www2.agenciatributaria.gob.es/wlpl/TIKE-CONT/ValidarQR",
            ivaPorDefecto = (p[K.ivaDef] ?: "21").toIntOrNull() ?: 21,
            primerArranqueHecho = (p[K.init] ?: "false").toBoolean()
        )
    }

    suspend fun guardar(context: Context, a: Ajustes) {
        context.ds.edit { p ->
            p[K.nombre] = a.emisorNombre
            p[K.nif] = a.emisorNif
            p[K.direccion] = a.emisorDireccion
            p[K.cp] = a.emisorCp
            p[K.ciudad] = a.emisorCiudad
            p[K.provincia] = a.emisorProvincia
            p[K.telefono] = a.emisorTelefono
            p[K.email] = a.emisorEmail
            p[K.web] = a.emisorWeb
            p[K.regimen] = a.regimen
            p[K.cabecera] = a.cabecera
            p[K.pie] = a.pie
            p[K.logo] = a.logoUri
            p[K.serie] = a.serie
            p[K.plantilla] = a.plantilla
            p[K.anchoTermica] = a.anchoTermicaMm.toString()
            p[K.anchoFuente] = a.anchoFuenteTermica.toString()
            p[K.prefijoQr] = a.prefijoQr
            p[K.ivaDef] = a.ivaPorDefecto.toString()
            p[K.init] = a.primerArranqueHecho.toString()
        }
    }
}
