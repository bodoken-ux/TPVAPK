package com.tpv.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.itextpdf.io.font.constants.StandardFonts
import com.itextpdf.io.image.ImageDataFactory
import com.itextpdf.kernel.colors.DeviceRgb
import com.itextpdf.kernel.font.PdfFont
import com.itextpdf.kernel.font.PdfFontFactory
import com.itextpdf.kernel.geom.PageSize
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.borders.Border
import com.itextpdf.layout.borders.SolidBorder
import com.itextpdf.layout.element.Cell
import com.itextpdf.layout.element.Image
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.properties.HorizontalAlignment
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.UnitValue
import com.tpv.app.data.Ajustes
import com.tpv.app.data.Factura
import com.tpv.app.data.LineaFactura
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Genera el PDF de la factura en la plantilla elegida.
 * A4 = factura completa. TERMICA_58 / TERMICA_80 = ticket.
 */
object PdfFactura {

    private const val ANCHO_58 = 58f
    private const val ANCHO_80 = 80f
    private const val MARGEN_TERMICA_MM = 3f

    fun generar(
        context: Context,
        a: Ajustes,
        f: Factura,
        lineas: List<LineaFactura>
    ): String? = try {
        val dir = File(context.filesDir, "facturas").apply { mkdirs() }
        val archivo = File(dir, "factura_${f.serie}_${f.numero.replace("/", "-")}.pdf")
        val esTermica = a.plantilla.startsWith("TERMICA")
        val anchoMm = if (esTermica) {
            if (a.anchoTermicaMm in listOf(58, 80)) a.anchoTermicaMm.toFloat() else ANCHO_80
        } else ANCHO_80

        val pageSize: PageSize = if (esTermica) {
            val mm = com.itextpdf.kernel.geom.PageSize(anchoMm * mmPt, 400 * mmPt)
            mm
        } else PageSize.A4

        val doc = PdfDocument(PdfWriter(archivo))
        doc.defaultPageSize = pageSize
        val document = Document(doc)
        document.setMargins(
            if (esTermica) MARGEN_TERMICA_MM * mmPt else 36f,
            if (esTermica) MARGEN_TERMICA_MM * mmPt else 36f,
            16f,
            if (esTermica) MARGEN_TERMICA_MM * mmPt else 36f
        )

        val fontReg = PdfFontFactory.createFont(StandardFonts.HELVETICA)
        val fontBold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD)

        if (esTermica) {
            ticket(document, a, f, lineas, fontReg, fontBold, anchoMm)
        } else {
            facturaA4(document, a, f, lineas, fontReg, fontBold, context)
        }

        // Aviso legal al pie, exigido por el Reglamento de facturación.
        document.add(
            Paragraph(avisoLegal(a, f))
                .setFont(fontReg).setFontSize(if (esTermica) 6f else 7f)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(4f)
        )
        if (a.pie.isNotBlank()) {
            document.add(
                Paragraph(a.pie).setFont(fontReg)
                    .setFontSize(if (esTermica) 7f else 8f)
                    .setTextAlignment(TextAlignment.CENTER)
            )
        }
        if (f.estado == "ANULADA") {
            document.add(
                Paragraph("FACTURA ANULADA (rectificada por ${f.anuladaPor})")
                    .setFont(fontBold).setFontSize(if (esTermica) 8f else 11f)
                    .setTextAlignment(TextAlignment.CENTER)
            )
        }

        document.close()
        archivo.absolutePath
    } catch (e: Exception) {
        null
    }

    private const val mmPt = 2.8346457f

    /* ---------------- Plantilla A4 ---------------- */

    private fun facturaA4(
        document: Document,
        a: Ajustes,
        f: Factura,
        lineas: List<LineaFactura>,
        fr: PdfFont,
        fb: PdfFont,
        context: Context
    ) {
        val acento = DeviceRgb(15, 23, 42)
        val gris = DeviceRgb(100, 116, 139)

        // Cabecera: logo opcional + datos del emisor a la izquierda, datos de la factura a la derecha
        val cabecera = Table(UnitValue.createPercentArray(floatArrayOf(60f, 40f))).useAllAvailableWidth()
        val izq = Cell().setBorder(Border.NO_BORDER)

        val logo = cargarLogo(context, a.logoUri)
        if (logo != null) {
            izq.add(
                Image(ImageDataFactory.create(logo)).setAutoScale(true)
                    .setMaxWidth(120f).setMaxHeight(60f)
                    .setHorizontalAlignment(HorizontalAlignment.LEFT).setMarginBottom(6f)
            )
        }
        if (a.cabecera.isNotBlank()) {
            izq.add(Paragraph(a.cabecera).setFont(fb).setFontSize(13f).setFontColor(acento))
        }
        izq.add(Paragraph(a.emisorNombre).setFont(fb).setFontSize(11f))
        if (a.emisorNif.isNotBlank()) izq.add(Paragraph("NIF: ${a.emisorNif}").setFont(fr).setFontSize(9f))
        val dirEmisor = listOfNotNull(
            a.emisorDireccion.takeIf { it.isNotBlank() },
            listOfNotNull(a.emisorCp.takeIf { it.isNotBlank() }, a.emisorCiudad.takeIf { it.isNotBlank() })
                .joinToString(" ").takeIf { it.isNotBlank() },
            a.emisorProvincia.takeIf { it.isNotBlank() }
        ).joinToString("\n")
        if (dirEmisor.isNotBlank()) izq.add(Paragraph(dirEmisor).setFont(fr).setFontSize(9f))
        val contacto = listOfNotNull(
            a.emisorTelefono.takeIf { it.isNotBlank() }?.let { "Tel.: $it" },
            a.emisorEmail.takeIf { it.isNotBlank() },
            a.emisorWeb.takeIf { it.isNotBlank() }
        ).joinToString("  ·  ")
        if (contacto.isNotBlank()) izq.add(Paragraph(contacto).setFont(fr).setFontSize(9f).setFontColor(gris))
        cabecera.addCell(izq)

        val der = Cell().setBorder(Border.NO_BORDER)
        val titulo = if (f.clienteId == null) "FACTURA SIMPLIFICADA" else "FACTURA"
        der.add(Paragraph(titulo).setFont(fb).setFontSize(16f).setFontColor(acento)
            .setTextAlignment(TextAlignment.RIGHT))
        der.add(Paragraph("Nº ${f.serie}-${f.numero}").setFont(fb).setFontSize(11f)
            .setTextAlignment(TextAlignment.RIGHT))
        der.add(Paragraph("Fecha: ${fecha(f.fecha)}").setFont(fr).setFontSize(9f)
            .setTextAlignment(TextAlignment.RIGHT))
        der.add(Paragraph("Forma de pago: ${f.formaPago}").setFont(fr).setFontSize(9f)
            .setTextAlignment(TextAlignment.RIGHT))
        cabecera.addCell(der)
        document.add(cabecera)
        document.add(Paragraph(" ").setFontSize(4f))

        // Receptor
        val tieneReceptor = f.clienteNombre.isNotBlank()
        val bloque = Table(UnitValue.createPercentArray(floatArrayOf(55f, 45f))).useAllAvailableWidth()
        val c1 = Cell().setBorder(Border.NO_BORDER)
        c1.add(Paragraph(if (tieneReceptor) "Datos del cliente" else "Cliente")
            .setFont(fb).setFontSize(9f).setFontColor(gris))
        if (tieneReceptor) {
            c1.add(Paragraph(f.clienteNombre).setFont(fb).setFontSize(10f))
            if (f.clienteNif.isNotBlank()) c1.add(Paragraph("NIF: ${f.clienteNif}").setFont(fr).setFontSize(9f))
            if (f.clienteDireccion.isNotBlank()) c1.add(Paragraph(f.clienteDireccion).setFont(fr).setFontSize(9f))
        } else {
            c1.add(Paragraph("Consumidor final").setFont(fr).setFontSize(9f))
        }
        bloque.addCell(c1)
        bloque.addCell(Cell().setBorder(Border.NO_BORDER))
        document.add(bloque)
        document.add(Paragraph(" ").setFontSize(4f))

        // Líneas
        val t = Table(UnitValue.createPercentArray(floatArrayOf(48f, 10f, 16f, 8f, 18f))).useAllAvailableWidth()
        listOf("Concepto", "Cant.", "P. unit.", "IVA", "Importe").forEachIndexed { i, s ->
            t.addHeaderCell(
                Cell().add(Paragraph(s).setFont(fb).setFontSize(9f).setFontColor(DeviceRgb(255, 255, 255)))
                    .setBackgroundColor(acento)
                    .setTextAlignment(if (i == 0) TextAlignment.LEFT else TextAlignment.RIGHT)
                    .setPadding(4f)
            )
        }
        lineas.forEach { l ->
            t.addCell(celda(l.concepto, fr, TextAlignment.LEFT))
            t.addCell(celda(num(l.cantidad), fr, TextAlignment.RIGHT))
            t.addCell(celda(eur(l.precioUnitario), fr, TextAlignment.RIGHT))
            t.addCell(celda("${l.iva}%", fr, TextAlignment.RIGHT))
            t.addCell(celda(eur(l.importe), fr, TextAlignment.RIGHT))
        }
        document.add(t)
        document.add(Paragraph(" ").setFontSize(6f))

        // Totales y desglose de IVA
        val resumen = Table(UnitValue.createPercentArray(floatArrayOf(50f, 50f))).useAllAvailableWidth()
        val izqT = Cell().setBorder(Border.NO_BORDER)
        izqT.add(Paragraph("Desglose de IVA").setFont(fb).setFontSize(9f).setFontColor(gris))
        val desglose = Table(UnitValue.createPercentArray(floatArrayOf(34f, 33f, 33f))).useAllAvailableWidth()
        listOf("Tipo", "Base", "Cuota").forEach { s ->
            desglose.addHeaderCell(
                Cell().add(Paragraph(s).setFont(fb).setFontSize(8f))
                    .setBorder(Border.NO_BORDER).setBorderBottom(SolidBorder(DeviceRgb(203, 213, 225), 0.5f))
            )
        }
        lineas.groupBy { it.iva }.forEach { (tipo, ls) ->
            val conIva = redondear(ls.sumOf { it.importe })
            val base = redondear(conIva / (1.0 + tipo / 100.0))
            val cuota = redondear(conIva - base)
            listOf("$tipo%", eur(base), eur(cuota)).forEach { s ->
                desglose.addCell(
                    Cell().add(Paragraph(s).setFont(fr).setFontSize(8f)).setBorder(Border.NO_BORDER).setPadding(2f)
                )
            }
        }
        izqT.add(desglose)
        resumen.addCell(izqT)

        val derT = Cell().setBorder(Border.NO_BORDER)
        val tot = Table(UnitValue.createPercentArray(floatArrayOf(60f, 40f))).useAllAvailableWidth()
        filaTotal(tot, "Base imponible", eur(f.baseTotal), fr, fb, false)
        filaTotal(tot, "Total IVA", eur(f.ivaTotal), fr, fb, false)
        filaTotal(tot, "TOTAL", eur(f.total), fr, fb, true, acento)
        derT.add(tot)
        resumen.addCell(derT)
        document.add(resumen)

        // QR de cotejo
        val urlQr = urlQr(a, f)
        val qr = qrBitmap(urlQr, 320)
        if (qr != null) {
            document.add(
                Paragraph("QR de cotejo").setFont(fr).setFontSize(7f).setFontColor(gris)
                    .setMarginTop(10f)
            )
            document.add(Image(ImageDataFactory.create(png(qr))).setWidth(110f).setHeight(110f))
            document.add(Paragraph(urlQr).setFont(fr).setFontSize(6f).setFontColor(gris))
        }
    }

    private fun filaTotal(
        t: Table, etiqueta: String, valor: String,
        fr: PdfFont, fb: PdfFont, destacado: Boolean = false,
        color: DeviceRgb? = null
    ) {
        val f = if (destacado) fb else fr
        val tam = if (destacado) 12f else 10f
        t.addCell(
            Cell().add(Paragraph(etiqueta).setFont(f).setFontSize(tam))
                .setBorder(Border.NO_BORDER).setPaddingRight(6f)
                .setTextAlignment(TextAlignment.RIGHT)
                .also { if (color != null) it.setFontColor(color) }
        )
        t.addCell(
            Cell().add(Paragraph(valor).setFont(f).setFontSize(tam))
                .setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT)
                .also { if (color != null) it.setFontColor(color) }
        )
    }

    private fun celda(texto: String, font: PdfFont, align: TextAlignment): Cell =
        Cell().add(Paragraph(texto).setFont(font).setFontSize(9f))
            .setBorder(Border.NO_BORDER)
            .setBorderBottom(SolidBorder(DeviceRgb(226, 232, 240), 0.4f))
            .setPadding(4f)
            .setTextAlignment(align)

    /* ---------------- Plantilla térmica ---------------- */

    private fun ticket(
        document: Document,
        a: Ajustes,
        f: Factura,
        lineas: List<LineaFactura>,
        fr: PdfFont,
        fb: PdfFont,
        anchoMm: Float
    ) {
        val util = anchoMm - 2 * MARGEN_TERMICA_MM
        val base = 7f + a.anchoFuenteTermica
        val centrado = TextAlignment.CENTER

        if (a.cabecera.isNotBlank()) {
            document.add(Paragraph(a.cabecera).setFont(fb).setFontSize(base + 2)
                .setTextAlignment(centrado))
        }
        document.add(Paragraph(a.emisorNombre).setFont(fb).setFontSize(base + 1).setTextAlignment(centrado))
        if (a.emisorNif.isNotBlank())
            document.add(Paragraph("NIF ${a.emisorNif}").setFont(fr).setFontSize(base).setTextAlignment(centrado))
        val dirEmisor = listOfNotNull(
            a.emisorDireccion.takeIf { it.isNotBlank() },
            listOfNotNull(a.emisorCp.takeIf { it.isNotBlank() }, a.emisorCiudad.takeIf { it.isNotBlank() })
                .joinToString(" ").takeIf { it.isNotBlank() }
        ).joinToString(" · ")
        if (dirEmisor.isNotBlank())
            document.add(Paragraph(dirEmisor).setFont(fr).setFontSize(base - 0.5f).setTextAlignment(centrado))
        if (a.emisorTelefono.isNotBlank())
            document.add(Paragraph("Tel. ${a.emisorTelefono}").setFont(fr).setFontSize(base - 0.5f)
                .setTextAlignment(centrado))

        document.add(separador(util, fr, base))

        val titulo = if (f.clienteId == null) "TICKET" else "FACTURA"
        document.add(Paragraph("$titulo  Nº ${f.serie}-${f.numero}").setFont(fb).setFontSize(base + 1)
            .setTextAlignment(centrado))
        document.add(Paragraph(fecha(f.fecha)).setFont(fr).setFontSize(base).setTextAlignment(centrado))

        if (f.clienteNombre.isNotBlank()) {
            document.add(separador(util, fr, base))
            document.add(Paragraph("Cliente: ${f.clienteNombre}").setFont(fr).setFontSize(base))
            if (f.clienteNif.isNotBlank())
                document.add(Paragraph("NIF: ${f.clienteNif}").setFont(fr).setFontSize(base))
            if (f.clienteDireccion.isNotBlank())
                document.add(Paragraph(f.clienteDireccion).setFont(fr).setFontSize(base - 0.5f))
        }

        document.add(separador(util, fr, base))

        val t = Table(UnitValue.createPercentArray(floatArrayOf(52f, 14f, 34f))).useAllAvailableWidth()
        lineas.forEach { l ->
            t.addCell(celdaTermica(l.concepto, fr, base, TextAlignment.LEFT))
            t.addCell(celdaTermica(if (l.cantidad % 1.0 == 0.0) l.cantidad.toInt().toString()
            else num(l.cantidad), fr, base, TextAlignment.RIGHT))
            t.addCell(celdaTermica(eur(l.importe), fr, base, TextAlignment.RIGHT))
        }
        document.add(t)

        document.add(separador(util, fr, base))
        document.add(Paragraph("Base imponible      ${eur(f.baseTotal)}").setFont(fr).setFontSize(base))
        lineas.groupBy { it.iva }.forEach { (tipo, ls) ->
            val conIva = redondear(ls.sumOf { it.importe })
            val base2 = redondear(conIva / (1.0 + tipo / 100.0))
            val cuota = redondear(conIva - base2)
            document.add(
                Paragraph("IVA $tipo%  base ${eur(base2)}  cuota ${eur(cuota)}")
                    .setFont(fr).setFontSize(base - 0.5f)
            )
        }
        document.add(separador(util, fr, base))
        document.add(Paragraph("TOTAL  ${eur(f.total)}").setFont(fb).setFontSize(base + 4))
        document.add(Paragraph("Forma de pago: ${f.formaPago}").setFont(fr).setFontSize(base))

        val qr = qrBitmap(urlQr(a, f), 320)
        if (qr != null) {
            val lado = util * mmPt - 10f
            document.add(
                Image(ImageDataFactory.create(png(qr))).setWidth(lado).setHeight(lado)
                    .setHorizontalAlignment(HorizontalAlignment.CENTER).setMarginTop(6f)
            )
        }
    }

    private fun celdaTermica(t: String, font: PdfFont, tam: Float, align: TextAlignment): Cell =
        Cell().add(Paragraph(t).setFont(font).setFontSize(tam))
            .setBorder(Border.NO_BORDER).setPadding(0f).setTextAlignment(align)

    private fun separador(anchoMm: Float, font: PdfFont, tam: Float): Paragraph {
        val guiones = "-".repeat((anchoMm / (tam * 0.5f)).toInt().coerceIn(8, 60))
        return Paragraph(guiones).setFont(font).setFontSize(tam).setTextAlignment(TextAlignment.CENTER)
    }

    /* ---------------- Utilidades ---------------- */

    private fun avisoLegal(a: Ajustes, f: Factura): String {
        val regimen = if (a.regimen == "autonomo") {
            "IVA incluido. Emisor acogido al régimen de estimación directa."
        } else {
            "IVA incluido."
        }
        return "$regimen Documento emitido conforme al Reglamento de facturación " +
                "(RD 1619/2012). Conserve este documento a efectos fiscales."
    }

    private fun urlQr(a: Ajustes, f: Factura): String {
        val nif = a.emisorNif.ifBlank { "00000000T" }
        val fecha = SimpleDateFormat("dd-MM-yyyy", Locale("es", "ES")).format(Date(f.fecha))
        return "${a.prefijoQr}?nif=$nif&numserie=${f.serie}${f.numero}&fecha=$fecha&importe=" +
                String.format(Locale.US, "%.2f", f.total)
    }

    private fun qrBitmap(texto: String, lado: Int): Bitmap? = try {
        val m = MultiFormatWriter().encode(texto, BarcodeFormat.QR_CODE, lado, lado)
        val bmp = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
        for (x in 0 until lado) for (y in 0 until lado) {
            bmp.setPixel(x, y, if (m[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
        bmp
    } catch (e: Exception) {
        null
    }

    private fun png(bmp: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun cargarLogo(context: Context, uri: String): ByteArray? = try {
        if (uri.isBlank()) null
        else context.contentResolver.openInputStream(Uri.parse(uri))?.use { it.readBytes() }
    } catch (e: Exception) {
        null
    }

    private fun redondear(v: Double): Double = Math.round(v * 100.0) / 100.0

    private fun eur(v: Double): String = String.format(Locale("es", "ES"), "%.2f €", v)

    private fun num(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString()
        else String.format(Locale("es", "ES"), "%.2f", v)

    private fun fecha(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "ES")).format(Date(millis))
}
