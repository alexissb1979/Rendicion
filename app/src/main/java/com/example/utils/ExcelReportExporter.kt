package com.example.utils

import android.content.Context
import androidx.core.content.FileProvider
import com.example.data.ClaimWithItems
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExcelReportExporter {

    fun exportToExcelCsv(context: Context, claims: List<ClaimWithItems>, fileName: String = "Reporte_Rendiciones.csv"): File {
        val file = File(context.cacheDir, fileName)
        val fos = FileOutputStream(file)
        // Write UTF-8 BOM byte sequence (\uFEFF) so Excel handles accents/ñ automatically
        val writer = OutputStreamWriter(fos, "UTF-8")
        writer.write("\uFEFF")

        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

        // CSV Header Row (Semicolon delimited for standard Excel in Spanish region)
        writer.write("N° Rendición;Título;Solicitante;Centro de Costos;Departamento;Estado;Fecha Rendición;N° Item;Categoría;Proveedor;Tipo Doc;N° Documento;Fecha Doc;Monto Item;Impuesto IVA;Monto Neto;Notas Item;Notas Rendición\n")

        for (claimWithItems in claims) {
            val claim = claimWithItems.claim
            val items = claimWithItems.items
            val claimDate = dateFormat.format(Date(claim.dateMillis))

            if (items.isEmpty()) {
                // Write single claim row without items
                writer.write("${escapeCsv(claim.claimNumber)};${escapeCsv(claim.title)};${escapeCsv(claim.employeeName)};${escapeCsv(claim.costCenter)};${escapeCsv(claim.department)};${escapeCsv(claim.status)};$claimDate;-;-;-;-;-;-;0;0;0;;${escapeCsv(claim.notes)}\n")
            } else {
                var itemIndex = 1
                for (item in items) {
                    val itemDate = dateFormat.format(Date(item.dateMillis))
                    val netAmount = item.amount - item.taxAmount
                    writer.write("${escapeCsv(claim.claimNumber)};${escapeCsv(claim.title)};${escapeCsv(claim.employeeName)};${escapeCsv(claim.costCenter)};${escapeCsv(claim.department)};${escapeCsv(claim.status)};$claimDate;$itemIndex;${escapeCsv(item.category)};${escapeCsv(item.supplier)};${escapeCsv(item.docType)};${escapeCsv(item.docNumber)};$itemDate;${item.amount.toInt()};${item.taxAmount.toInt()};${netAmount.toInt()};${escapeCsv(item.notes)};${escapeCsv(claim.notes)}\n")
                    itemIndex++
                }
            }
        }

        writer.flush()
        writer.close()
        fos.close()

        return file
    }

    private fun escapeCsv(value: String): String {
        if (value.contains(";") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\""
        }
        return value
    }

    fun getFileUri(context: Context, file: File) =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
