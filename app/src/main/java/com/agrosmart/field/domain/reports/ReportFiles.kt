package com.agrosmart.field.domain.reports

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ReportFormat(val label: String, val extension: String, val mimeType: String) {
    PDF("PDF", "pdf", "application/pdf"),
    XLSX("Excel (XLSX)", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    CSV("CSV", "csv", "text/csv")
}

object ReportFiles {

    fun fileName(data: ReportData, format: ReportFormat): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(data.generatedAtEpochMs))
        return "agrosmart-reporte-$stamp.${format.extension}"
    }

    fun writeToCache(context: Context, data: ReportData, format: ReportFormat): File {
        val dir = File(context.cacheDir, "reportes").apply { mkdirs() }
        val file = File(dir, fileName(data, format))
        file.outputStream().use { write(data, format, it) }
        return file
    }

    fun writeToUri(context: Context, data: ReportData, format: ReportFormat, uri: Uri) {
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("No se pudo abrir el destino seleccionado.")
        stream.use { write(data, format, it) }
    }

    private fun write(data: ReportData, format: ReportFormat, output: OutputStream) {
        when (format) {
            ReportFormat.CSV -> output.write(CsvReportGenerator.generate(data).toByteArray(Charsets.UTF_8))
            ReportFormat.XLSX -> XlsxReportGenerator.write(data, output)
            ReportFormat.PDF -> PdfReportGenerator.write(data, output)
        }
    }
}
