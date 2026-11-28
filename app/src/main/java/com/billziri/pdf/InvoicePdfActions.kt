package com.billziri.pdf

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.billziri.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object InvoicePdfActions {
    /** Renders the stored invoice to cache/invoices/<number>.pdf and returns the file; null if it no longer exists. */
    suspend fun render(context: Context, invoiceId: Long): File? = withContext(Dispatchers.IO) {
        val db = AppDatabase.get(context)
        val invoice = db.invoices().get(invoiceId) ?: return@withContext null
        val lines = db.invoices().lines(invoiceId)
        val seller = db.businessProfile().get() ?: return@withContext null
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        // Invoice numbers are user-visible text; keep the filename safe.
        val file = File(dir, invoice.number.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".pdf")
        FileOutputStream(file).use { InvoicePdfGenerator.write(InvoiceDocument(invoice, lines, seller), it) }
        file
    }

    /** Renders an unsaved draft to cache/invoices/preview.pdf. */
    suspend fun renderDraft(context: Context, doc: InvoiceDocument): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        File(dir, "preview.pdf").also { file ->
            FileOutputStream(file).use { InvoicePdfGenerator.write(doc, it) }
        }
    }

    /** Opens the PDF in an installed viewer; falls back to the print preview when there is none. */
    fun view(context: Context, file: File, jobName: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: android.content.ActivityNotFoundException) {
            print(context, file, jobName)
        }
    }

    /** Opens the system share sheet (WhatsApp, email, Drive...) with the PDF attached. */
    fun share(context: Context, file: File, subject: String) = shareFile(context, file, "application/pdf", subject, "Share invoice")

    /** Shares any file under cache/invoices/ (the only path the FileProvider exposes). */
    fun shareFile(context: Context, file: File, mime: String, subject: String, chooserTitle: String, text: String? = null) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            if (text != null) putExtra(Intent.EXTRA_TEXT, text)
            // ClipData makes the read grant reach the chooser (for its preview) as well as the target app.
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Hands the PDF to the system print dialog (also offers "Save as PDF"). */
    fun print(context: Context, file: File, jobName: String) {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        pm.print(jobName, FileAdapter(file, jobName), PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
    }

    private class FileAdapter(private val file: File, private val name: String) : PrintDocumentAdapter() {
        override fun onLayout(
            old: PrintAttributes?, new: PrintAttributes?, signal: CancellationSignal?,
            callback: LayoutResultCallback, extras: Bundle?,
        ) {
            if (signal?.isCanceled == true) return callback.onLayoutCancelled()
            callback.onLayoutFinished(
                PrintDocumentInfo.Builder(name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(),
                true,
            )
        }

        override fun onWrite(pages: Array<out PageRange>?, dest: ParcelFileDescriptor, signal: CancellationSignal?, callback: WriteResultCallback) {
            try {
                FileInputStream(file).use { input ->
                    FileOutputStream(dest.fileDescriptor).use { input.copyTo(it) }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            }
        }
    }
}
