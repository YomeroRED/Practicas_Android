package com.example.miniproyecto03.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FotoHelper {

    private fun carpeta(context: Context): File =
        File(context.filesDir, "photos").apply { if (!exists()) mkdirs() }

    // Crea un archivo nuevo y vacío para una foto
    fun crearArchivo(context: Context): File {
        val nombre = "IMG_" +
                SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date()) + ".jpg"
        return File(carpeta(context), nombre)
    }

    // URI segura que la app de cámara usa para escribir la foto
    fun uriParaCamara(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)

    // Copia la imagen elegida en la galería a la carpeta de la app
    fun copiarDesdeUri(context: Context, uri: Uri): File? {
        return try {
            val destino = crearArchivo(context)
            val entrada = context.contentResolver.openInputStream(uri) ?: return null
            entrada.use { input ->
                destino.outputStream().use { output -> input.copyTo(output) }
            }
            destino
        } catch (e: Exception) {
            null
        }
    }

    fun borrar(fotoUri: String) {
        if (fotoUri.isEmpty()) return
        val ruta = Uri.parse(fotoUri).path ?: return
        File(ruta).delete()
    }
}