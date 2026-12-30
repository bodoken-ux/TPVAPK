package com.tpv.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Abre Gmail (o el cliente de correo del dispositivo) con la factura adjunta. */
object EnviarFactura {

    fun porGmail(context: Context, emailDestino: String, asunto: String, cuerpo: String, pdfPath: String) {
        val uri = uriPdf(context, pdfPath) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(emailDestino))
            putExtra(Intent.EXTRA_SUBJECT, asunto)
            putExtra(Intent.EXTRA_TEXT, cuerpo)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        // Se intenta Gmail primero; si no está instalado, se abre el selector.
        val soloGmail = Intent(intent).setPackage("com.google.android.gm")
        try {
            context.startActivity(soloGmail)
        } catch (e: Exception) {
            context.startActivity(Intent.createChooser(intent, "Enviar factura"))
        }
    }

    fun abrirPdf(context: Context, pdfPath: String) {
        val uri = uriPdf(context, pdfPath) ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            context.startActivity(Intent.createChooser(intent, "Abrir factura"))
        }
    }

    fun compartir(context: Context, pdfPath: String) {
        val uri = uriPdf(context, pdfPath) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir factura"))
    }

    private fun uriPdf(context: Context, pdfPath: String): Uri? {
        val f = File(pdfPath)
        if (!f.exists()) return null
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
    }
}
