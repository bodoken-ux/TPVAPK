# TPV Android — punto de venta con facturación

Aplicación Android de punto de venta escrita en Kotlin y Jetpack Compose. Funciona en
**modo tienda** y en **modo restaurante**, y el modo elegido se conserva hasta que lo
cambies. Gestiona catálogo por categorías, ventas, mesas con cuentas abiertas, clientes,
numeración correlativa y emisión de PDF en plantilla A4 o en formato térmico de 58 / 80 mm,
con envío por Gmail.

## Los dos modos

**Tienda.** Rejilla de artículos con pestañas de categoría, carrito, descuento por línea y
por ticket, propina, cobro en efectivo con cálculo del cambio y formas de pago. En apaisado
el carrito se coloca al lado de la rejilla; en vertical se abre a pantalla completa.

**Restaurante.** El mapa de mesas sustituye a la rejilla: cada mesa muestra si tiene cuenta
abierta, y al tocarla se entra en su comanda. Desde ahí se marcha la comanda a cocina, se
guarda la cuenta sin cerrarla o se cobra y se libera la mesa.

Puedes cambiar de modo desde **Ajustes → Modo**; queda guardado y la pantalla de venta se
adapta al instante.

## Qué incluye

- **Artículos:** nombre, precio con IVA incluido, tipo de IVA (21 / 10 / 4 / 0), código de
  barras y categoría.
- **Categorías:** con nombre e icono, se muestran como pestañas en la venta. Al borrar una
  categoría sus artículos no se pierden, quedan sin asignar.
- **Mesas:** se crean en bloque por zonas (Salón, Terraza, Barra, Reservado, Para llevar)
  y admiten número de comensales.
- **Clientes:** nombre o razón social, NIF/CIF, dirección y correo. Con correo guardado, el
  envío de la factura queda a un toque.
- **Historial:** filtros (todas, hoy, anuladas), apertura del PDF, envío por correo,
  compartir y anulación con número de rectificación.
- **Cierre de caja:** total del día, IVA repercutido, descuentos y desglose por forma de pago.
- **PDF:** desglose de IVA por tipo calculado sobre el importe ya descontado, total, QR de
  cotejo y aviso legal.

## Numeración

Por serie y año, con formato `AÑO-0001`. Es correlativa y sin huecos: al anular una factura
se emite un número nuevo de rectificación y el registro original se conserva marcado como
`ANULADA`.

## Cómo compilar el APK

### Opción 1 — GitHub Actions

1. Sube el contenido de esta carpeta a la raíz de un repositorio.
2. Comprueba que existe `.github/workflows/build.yml`; al hacer push en `main` compila solo.
3. En la pestaña **Actions**, abre la ejecución terminada y descarga el artefacto
   `TPV-debug-apk`. Dentro está el APK.

### Opción 2 — Android Studio

1. *Open* sobre esta carpeta y espera a que sincronice Gradle.
2. Probar: *Run ▸ Run 'app'*. APK firmado: *Build ▸ Generate Signed Bundle / APK ▸ APK*.

### Opción 3 — Línea de comandos

```bash
gradle assembleDebug     # APK en app/build/outputs/apk/debug/
gradle assembleRelease   # versión de publicación
```

## Envío por Gmail

La aplicación **no guarda ninguna contraseña de correo**. Genera el PDF y abre Gmail con el
destinatario, el asunto, el cuerpo y el archivo adjuntos; tú confirmas el envío. Así no hay
credenciales dentro del APK, que cualquiera puede descompilar.

## Dónde se guardan los datos

Todo queda en el dispositivo: base de datos SQLite (`tpv.db`) y los PDF en `files/facturas`.
Al actualizar desde una versión anterior se conservan artículos, clientes y facturas; las
tablas nuevas se crean solas. Desinstalar borra los datos, así que conviene guardar copia de
los PDF periódicamente.

## Aviso legal

Este software **no es un sistema de facturación verificado**. La Ley 18/2022 (Crea y Crece)
y el Reglamento Verifactu exigen, para los sistemas de facturación de empresas y autónomos,
registro inalterable, huella o hash encadenado entre registros y, según el caso, remisión de
los registros a la AEAT. Esta aplicación genera el QR de cotejo y conserva los registros,
pero no encadena hashes ni se comunica con la AEAT. Sirve para control interno y para
facturas simplificadas a particulares; para facturar a empresas o profesionales hace falta
software homologado. Consúltalo con un asesor fiscal.

## Estructura del código

```
app/src/main/java/com/tpv/app/
├── MainActivity.kt        Navegación; decide tienda o restaurante y vertical u horizontal
├── TpvViewModel.kt        Estado, carrito, mesas, emisión, anulación y cierre de caja
├── PdfFactura.kt          PDF en A4, térmica 80 y térmica 58
├── EnviarFactura.kt       Envío por Gmail, apertura y uso compartido del PDF
├── data/
│   ├── Db.kt              Room: artículos, categorías, clientes, facturas, mesas, consumos
│   └── Ajustes.kt         DataStore: modo de trabajo y configuración del emisor
└── ui/
    ├── MainActivity         Va en el paquete raíz
    ├── Componentes.kt     Tarjeta de artículo, categorías, rejilla y bloques de importe
    ├── VentaTienda.kt     Venta en modo tienda y carrito
    ├── VentaRestaurante.kt Mapa de mesas y comanda
    ├── CategoriasScreen.kt Categorías y mesas
    ├── ProductosScreen.kt / ClientesScreen.kt / HistorialScreen.kt / AjustesScreen.kt
    └── theme/Theme.kt     Tema Material 3
```

## Requisitos

- Android 8.0 (API 26) o superior
- Android Studio Ladybug o superior, o JDK 17 con Gradle 8.9
