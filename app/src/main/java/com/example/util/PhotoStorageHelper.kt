package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale

object PhotoStorageHelper {

    fun createCameraPhotoFile(context: Context): Pair<Uri, File> {
        val certDir = File(context.filesDir, "certificates").apply { mkdirs() }
        val file = File(certDir, "cert_cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    fun saveCertificateImage(context: Context, sourceUri: Uri): String? {
        return try {
            val certDir = File(context.filesDir, "certificates").apply { mkdirs() }
            val fileName = "cert_${System.currentTimeMillis()}.jpg"
            val destFile = File(certDir, fileName)

            context.contentResolver.openInputStream(sourceUri)?.use { input: InputStream ->
                FileOutputStream(destFile).use { output: FileOutputStream ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun deleteCertificateImage(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        try {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun dialPhone(context: Context, phoneNumber: String) {
        val cleanNumber = phoneNumber.replace("[^0-9+]".toRegex(), "")
        if (cleanNumber.isBlank()) {
            Toast.makeText(context, context.getString(R.string.err_invalid_phone), Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$cleanNumber")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openWhatsApp(context: Context, phoneNumber: String, message: String = "") {
        val trimmed = phoneNumber.trim()
        val hasPlus = trimmed.startsWith("+")
        val cleanNumber = trimmed.replace("[^0-9]".toRegex(), "")
        if (cleanNumber.isBlank()) {
            Toast.makeText(context, context.getString(R.string.err_no_whatsapp_phone), Toast.LENGTH_SHORT).show()
            return
        }
        val formattedNumber = when {
            hasPlus -> cleanNumber
            cleanNumber.startsWith("00") -> cleanNumber.removePrefix("00")
            Locale.getDefault().country.equals("IT", ignoreCase = true) && !cleanNumber.startsWith("39") && cleanNumber.length <= 10 ->
                "39$cleanNumber"
            else -> cleanNumber
        }
        val url = "https://api.whatsapp.com/send?phone=$formattedNumber&text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.err_no_whatsapp_app), Toast.LENGTH_SHORT).show()
        }
    }

    fun sendEmail(context: Context, email: String, subject: String = "", body: String = "") {
        if (email.isBlank()) {
            Toast.makeText(context, context.getString(R.string.err_invalid_email), Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.err_no_email_app), Toast.LENGTH_SHORT).show()
        }
    }
}
