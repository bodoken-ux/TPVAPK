package com.tpv.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.weight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tpv.app.ui.AjustesScreen
import com.tpv.app.ui.CapaMesas
import com.tpv.app.ui.CarritoTienda
import com.tpv.app.ui.ClientesScreen
import com.tpv.app.ui.HistorialScreen
import com.tpv.app.ui.MesasScreen
import com.tpv.app.ui.ProductosScreen
import com.tpv.app.ui.CategoriasScreen
import com.tpv.app.ui.VentaRestauranteScreen
import com.tpv.app.ui.VentaTiendaScreen
import com.tpv.app.ui.theme.TPVTheme

class MainActivity : ComponentActivity() {

    private val vm: TpvViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TPVTheme {
                AppRoot(vm)
            }
        }
    }
}

private data class Destino(val ruta: String, val etiqueta: String, val icono: ImageVector)

@Composable
fun AppRoot(vm: TpvViewModel) {
    val nav = rememberNavController()
    val vertical = LocalConfiguration.current.orientation ==
            android.content.res.Configuration.ORIENTATION_PORTRAIT
    val modoRestaurante = vm.ajustes.modo == "RESTAURANTE"

    var mostrarCarrito by remember { mutableStateOf(true) }

    val destinos = buildList {
        add(Destino("tpv", if (modoRestaurante) "Mesas" else "TPV", Icons.Filled.ShoppingCart))
        add(Destino("historial", "Historial", Icons.Filled.Receipt))
        add(Destino("productos", "Artículos", Icons.Filled.Inventory))
        add(Destino("clientes", "Clientes", Icons.Filled.People))
        add(Destino("ajustes", "Ajustes", Icons.Filled.Settings))
    }

    val backStack by nav.currentBackStackEntryAsState()
    val actual = backStack?.destination?.route
    val enTpv = actual == "tpv"

    Scaffold(
        bottomBar = {
            // En venta (tienda o mesa abierta) la navegación se oculta: la venta ocupa la pantalla.
            val ocultar = enTpv && (mostrarCarrito || vm.vendiendoMesa)
            if (!ocultar) {
                NavigationBar {
                    destinos.forEach { d ->
                        NavigationBarItem(
                            selected = actual == d.ruta,
                            onClick = {
                                if (actual != d.ruta) {
                                    nav.navigate(d.ruta) {
                                        popUpTo("tpv") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(d.icono, contentDescription = d.etiqueta) },
                            label = { Text(d.etiqueta) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "tpv",
            modifier = Modifier.padding(padding)
        ) {
            composable("tpv") {
                when {
                    modoRestaurante && vm.vendiendoMesa -> VentaRestauranteScreen(
                        vm = vm,
                        anchoCarta = if (vertical) 108.dp else 120.dp
                    )

                    modoRestaurante -> CapaMesas(vm)

                    // Tienda: en horizontal el carrito acompaña a la rejilla; en vertical va aparte.
                    mostrarCarrito && !vertical -> Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            VentaTiendaScreen(vm, mostrarCarrito = true,
                                onAlternarCarrito = { mostrarCarrito = false })
                        }
                        com.tpv.app.ui.VerticalDivider()
                        Box(Modifier.width(340.dp)) {
                            CarritoTienda(vm)
                        }
                    }

                    mostrarCarrito -> CarritoTienda(vm)
                    else -> VentaTiendaScreen(vm, mostrarCarrito = false,
                        onAlternarCarrito = { mostrarCarrito = true })
                }
            }
            composable("historial") { HistorialScreen(vm) }
            composable("productos") { ProductosScreen(vm) }
            composable("clientes") { ClientesScreen(vm) }
            composable("ajustes") { AjustesScreen(vm) }
            composable("categorias") { CategoriasScreen(vm) }
            composable("mesas") { MesasScreen(vm) }
        }
    }
}
