package com.tpv.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tpv.app.ui.AjustesScreen
import com.tpv.app.ui.ClientesScreen
import com.tpv.app.ui.HistorialScreen
import com.tpv.app.ui.ProductosScreen
import com.tpv.app.ui.TpvScreen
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
    val destinos = listOf(
        Destino("tpv", "TPV", Icons.Filled.Receipt),
        Destino("historial", "Historial", Icons.Filled.Inventory),
        Destino("productos", "Productos", Icons.Filled.Inventory),
        Destino("clientes", "Clientes", Icons.Filled.People),
        Destino("ajustes", "Ajustes", Icons.Filled.Settings)
    )

    val backStack by nav.currentBackStackEntryAsState()
    val actual = backStack?.destination?.route

    Scaffold(
        bottomBar = {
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
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "tpv",
            modifier = Modifier.padding(padding)
        ) {
            composable("tpv") { TpvScreen(vm) }
            composable("historial") { HistorialScreen(vm) }
            composable("productos") { ProductosScreen(vm) }
            composable("clientes") { ClientesScreen(vm) }
            composable("ajustes") { AjustesScreen(vm) }
        }
    }
}
