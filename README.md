# TPV Android — punto de venta con facturación

Aplicación Android de punto de venta escrita en Kotlin y Jetpack Compose. Gestiona
catálogo, ventas, clientes, numeración correlativa de facturas y emisión de PDF en
plantilla A4 o en formato térmico de 58 / 80 mm, con envío por Gmail.

## Qué incluye

- **Venta (TPV):** rejilla de productos, búsqueda, carrito, líneas libres, formas de
  pago (efectivo, tarjeta, Bizum, transferencia), desglose de base e IVA en vivo.
- **Productos:** nombre, precio con IVA incluido, tipo de IVA (21 / 10 / 4 / 0) y
  código de barras.
- **Clientes:** nombre o razón social, NIF/CIF, dirección completa y correo. Si asocias
  un cliente a la venta, la factura sale completa; si no, sale como factura simplificada.
- **Historial:** listado de facturas, apertura del PDF, reenvío por correo y anulación
  (la factura anulada se conserva y recibe un número de rectificación).
- **Ajustes:** datos fiscales del emisor, régimen (autónomo o sociedad), logo, textos
  de cabecera y pie, serie y numeración, plantilla de impresión y URL del QR de cotejo.
- **PDF:** generado con iText. Incluye desglose de IVA por tipo, total, QR y aviso legal.

## Numeración

Las facturas se numeran por serie y año con formato `AÑO-0001` (por ejemplo `2026-0001`).
La numeración es correlativa y no se reutiliza: al anular una factura se emite un número
nuevo de rectificación y el registro original se conserva marcado como `ANULADA`.

## Cómo compilar el APK

### Opción 1 — GitHub Actions (sin instalar nada)

1. Crea un repositorio en GitHub y sube todo el contenido de esta carpeta.
2. Al hacer *push* en la rama `main`, el flujo `.github/workflows/build.yml` compila solo.
3. Entra en la pestaña **Actions**, abre la ejecución terminada y descarga el artefacto
   `TPV-debug-apk`. Dentro está el `.apk`.
4. Pásalo al móvil, permite la instalación desde fuentes desconocidas e instálalo.

### Opción 2 — Android Studio

1. Abre Android Studio (Ladybug o superior) y elige *Open* sobre esta carpeta.
2. Espera a que sincronice Gradle; descargará el SDK y las dependencias.
3. Para probar: *Run ▸ Run 'app'* con el móvil conectado por USB.
4. Para el APK definitivo: *Build ▸ Generate Signed Bundle / APK ▸ APK*, crea un
   almacén de claves y firma. El archivo queda en `app/release/`.

### Opción 3 — Línea de comandos

```bash
gradle assembleDebug
# APK en app/build/outputs/apk/debug/app-debug.apk
```

Para una versión de publicación:

```bash
gradle assembleRelease
```

## Envío de facturas por Gmail

La aplicación **no guarda ninguna contraseña de correo**. Genera el PDF y abre Gmail con
el destinatario, el asunto, el cuerpo y el archivo ya adjuntos; tú pulsas enviar. Esto
evita exponer credenciales dentro del APK, que cualquiera puede descompilar.

Si el cliente tiene correo guardado, el botón **Enviar** del historial aparece activo.
Si Gmail no está instalado, se abre el selector de aplicaciones de correo.

## Dónde se guardan los datos

Todo queda en el propio dispositivo: la base de datos SQLite (`tpv.db`) y los PDF en la
carpeta interna `files/facturas`. No se envía nada a ningún servidor. Si desinstalas la
aplicación, se pierden los datos, así que conviene hacer copias de seguridad periódicas
del PDF de cada factura.

## Aviso legal

Este software **no es un sistema de facturación verificado**. La Ley 18/2022 (Crea y
Crece) y el Reglamento Verifactu exigen, para los sistemas de facturación de empresas y
autónomos, requisitos de registro inalterable, huella o hash encadenado entre registros
y, según el caso, remisión de los registros a la AEAT. Esta aplicación:

- genera un QR de cotejo y conserva los registros, pero
- no firma ni encadena los registros electrónicamente, y
- no se comunica con la AEAT.

Es válida para llevar tu control interno y para emitir facturas simplificadas a
particulares. Si facturas a empresas o profesionales, o si superas los límites de
módulos, necesitas software homologado. Consulta tu caso con un asesor fiscal antes de
usarla en producción.

## Estructura del código

```
app/src/main/java/com/tpv/app/
├── MainActivity.kt        Navegación y contenedor principal
├── TpvViewModel.kt        Estado, carrito, emisión y anulación
├── PdfFactura.kt          Generación del PDF (A4, térmica 80 y 58 mm)
├── EnviarFactura.kt       Envío por Gmail y apertura del PDF
├── data/
│   ├── Db.kt              Entidades Room, DAO y base de datos
│   └── Ajustes.kt         Ajustes persistidos con DataStore
└── ui/
    ├── Pantallas.kt       Venta, historial, productos y clientes
    ├── AjustesScreen.kt   Configuración del emisor y las plantillas
    └── theme/Theme.kt     Tema Material 3
```

## Requisitos

- Android 8.0 (API 26) o superior
- Android Studio Ladybug o superior, o JDK 17 con Gradle 8.9
