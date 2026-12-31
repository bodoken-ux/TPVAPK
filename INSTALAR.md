# Cómo actualizar el proyecto en GitHub

La versión 2.0 añade categorías, modo restaurante con mesas, rediseño de la pantalla de
venta y adaptación a la orientación del teléfono. Cambian varios archivos y se añaden
tres nuevos, así que lo más sencillo es reemplazar el contenido completo.

## Opción rápida

1. Descarga el ZIP `TPV-Android.zip`.
2. Descomprímelo en tu ordenador.
3. En tu repositorio de GitHub, borra los archivos que ya no existen y sube los nuevos.
   Como GitHub no permite borrar carpetas enteras de una vez, lo más cómodo es crear un
   repositorio nuevo con el contenido actualizado y usarlo desde ahí.

## Archivos que han cambiado respecto a la versión anterior

Repositorio → `app/src/main/java/com/tpv/app/`

| Archivo | Estado |
|---|---|
| `MainActivity.kt` | Modificado |
| `TpvViewModel.kt` | Modificado |
| `PdfFactura.kt` | Sin cambios |
| `data/Db.kt` | Modificado (categorías, mesas y consumos) |
| `data/Ajustes.kt` | Modificado (modo de trabajo, stock, tarjeta) |
| `ui/Pantallas.kt` | **Eliminado**: se dividió en archivos por pantalla |
| `ui/Componentes.kt` | Nuevo |
| `ui/VentaTienda.kt` | Nuevo |
| `ui/VentaRestaurante.kt` | Nuevo |
| `ui/CategoriasScreen.kt` | Nuevo |
| `ui/ProductosScreen.kt` | Nuevo |
| `ui/ClientesScreen.kt` | Nuevo |
| `ui/HistorialScreen.kt` | Nuevo |
| `ui/AjustesScreen.kt` | Modificado |

Acuérdate de **borrar `ui/Pantallas.kt`** del repositorio: si se queda ahí, tendrás clases
duplicadas y la compilación fallará.

## Después de subir

El flujo de GitHub Actions compila solo al hacer push. Si aparece un error, abre la
ejecución en la pestaña **Actions**, entra en el paso que falla y copia el texto: con eso
se corrige en el código.

## Recomendación

Si vas a tocar el proyecto a menudo, instala **Android Studio**, abre la carpeta del
proyecto y usa *Build ▸ Build APK(s)*. Te muestra todos los errores de golpe en lugar de
uno por ejecución, y puedes probar la app en el móvil por USB sin subir nada a GitHub.
