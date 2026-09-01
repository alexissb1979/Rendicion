package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.ClaimWithItems
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.R

object PdfReportExporter {

    fun generatePdfReport(context: Context, claimWithItems: ClaimWithItems): File {
        val pdfDocument = PdfDocument()
        val claim = claimWithItems.claim
        val items = claimWithItems.items

        // Page size: A4 standard (595 x 842 points)
        val pageWidth = 595
        val pageHeight = 842

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply {
            maximumFractionDigits = 0
        }

        // --- PAGE 1: Summary Report & Itemized Table ---
        val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page1 = pdfDocument.startPage(pageInfo1)
        val canvas1 = page1.canvas
        val paint = Paint().apply { isAntiAlias = true }

        // Header Background (Franja Azul superior reducida)
        paint.color = Color.parseColor("#0061A4") // Professional Polish Primary Blue
        canvas1.drawRect(0f, 0f, pageWidth.toFloat(), 55f, paint)

        // Draw Company Logo if possible
        var textLeftMargin = 25f
        try {
            val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_grupo_antko)
            if (logoBitmap != null) {
                val logoW = 95f
                val logoH = logoW * (logoBitmap.height.toFloat() / logoBitmap.width.toFloat())
                val scaledLogo = Bitmap.createScaledBitmap(logoBitmap, logoW.toInt(), Math.max(1, logoH.toInt()), true)
                canvas1.drawBitmap(scaledLogo, 20f, (55f - logoH) / 2f, paint)
                textLeftMargin = 125f
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Title
        paint.color = Color.WHITE
        paint.textSize = 14f
        paint.isFakeBoldText = true
        canvas1.drawText("REPORTE DE RENDICIÓN DE GASTOS", textLeftMargin, 28f, paint)

        paint.textSize = 10f
        paint.isFakeBoldText = false
        canvas1.drawText("N° ${claim.claimNumber}", textLeftMargin, 44f, paint)

        // Metadata Card
        var yPos = 68f
        paint.color = Color.parseColor("#F8FAFC")
        canvas1.drawRoundRect(RectF(30f, yPos, pageWidth - 30f, yPos + 95f), 10f, 10f, paint)

        paint.color = Color.parseColor("#E2E8F0")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas1.drawRoundRect(RectF(30f, yPos, pageWidth - 30f, yPos + 95f), 10f, 10f, paint)

        paint.style = Paint.Style.FILL
        paint.textSize = 10.5f
        paint.isFakeBoldText = true
        paint.color = Color.parseColor("#334155")

        canvas1.drawText("Título / Motivo:", 42f, yPos + 24f, paint)
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#0F172A")
        canvas1.drawText(claim.title, 140f, yPos + 24f, paint)

        paint.isFakeBoldText = true
        paint.color = Color.parseColor("#334155")
        canvas1.drawText("Solicitante:", 42f, yPos + 48f, paint)
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#0F172A")
        canvas1.drawText(claim.employeeName, 140f, yPos + 48f, paint)

        paint.isFakeBoldText = true
        paint.color = Color.parseColor("#334155")
        canvas1.drawText("Empresa / Sociedad:", 42f, yPos + 72f, paint)
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#0F172A")
        canvas1.drawText("${claim.costCenter} (${claim.department})", 140f, yPos + 72f, paint)

        paint.isFakeBoldText = true
        paint.color = Color.parseColor("#334155")
        canvas1.drawText("Fecha Emisión:", 350f, yPos + 48f, paint)
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#0F172A")
        canvas1.drawText(dateFormat.format(Date(claim.dateMillis)), 435f, yPos + 48f, paint)

        // Section Title: Detalle de Gastos
        yPos += 112f
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 12f
        paint.isFakeBoldText = true
        canvas1.drawText("DETALLE DE DOCUMENTOS Y BOLETAS", 30f, yPos, paint)

        // Table Header
        yPos += 12f
        paint.color = Color.parseColor("#1E293B")
        canvas1.drawRect(30f, yPos, pageWidth - 30f, yPos + 22f, paint)

        paint.color = Color.WHITE
        paint.textSize = 8f
        paint.isFakeBoldText = true

        canvas1.drawText("#", 33f, yPos + 15f, paint)
        canvas1.drawText("Categoría", 48f, yPos + 15f, paint)
        canvas1.drawText("Proveedor", 105f, yPos + 15f, paint)
        canvas1.drawText("Tipo/N° Doc", 178f, yPos + 15f, paint)
        canvas1.drawText("Fecha", 238f, yPos + 15f, paint)
        canvas1.drawText("Observaciones", 285f, yPos + 15f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas1.drawText("Monto", pageWidth - 35f, yPos + 15f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Table Rows
        yPos += 22f
        var rowIndex = 1
        val notesPaint = Paint(paint).apply {
            textSize = 7.5f
            isFakeBoldText = false
            color = Color.parseColor("#334155")
        }

        for (item in items) {
            val noteLines = wrapText(item.notes, notesPaint, 200f)
            val rowLineCount = noteLines.size
            val rowHeight = Math.max(20f, 8f + rowLineCount * 10f)

            if (yPos + rowHeight > pageHeight - 170f) break // Ensure space for totals & signature

            val rowBg = if (rowIndex % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
            paint.color = rowBg
            canvas1.drawRect(30f, yPos, pageWidth - 30f, yPos + rowHeight, paint)

            paint.color = Color.parseColor("#334155")
            paint.textSize = 7.5f
            paint.isFakeBoldText = false

            val textBaseline = yPos + 13f

            canvas1.drawText("$rowIndex", 33f, textBaseline, paint)
            canvas1.drawText(item.category.take(13), 48f, textBaseline, paint)
            canvas1.drawText(item.supplier.take(16), 105f, textBaseline, paint)
            canvas1.drawText("${item.docType} ${item.docNumber}".take(14), 178f, textBaseline, paint)
            canvas1.drawText(dateFormat.format(Date(item.dateMillis)), 238f, textBaseline, paint)

            // Draw multi-line Observaciones
            var lineY = textBaseline
            for (line in noteLines) {
                canvas1.drawText(line, 285f, lineY, paint)
                lineY += 10f
            }

            paint.isFakeBoldText = true
            paint.color = Color.parseColor("#0F172A")
            paint.textAlign = Paint.Align.RIGHT
            canvas1.drawText(currencyFormat.format(item.amount), pageWidth - 35f, textBaseline, paint)
            paint.textAlign = Paint.Align.LEFT

            yPos += rowHeight
            rowIndex++
        }

        // Divider Line
        paint.color = Color.parseColor("#CBD5E1")
        paint.strokeWidth = 1.5f
        canvas1.drawLine(30f, yPos, pageWidth - 30f, yPos, paint)

        // --- RESUMEN POR CATEGORÍAS & RESUMEN DE SALDO LIQUIDACIÓN ---
        yPos += 15f

        val categoryTotals = items.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        val categoryBoxHeight = Math.max(80f, 30f + (categoryTotals.size * 18f))
        val totalBoxHeight = 85f
        val summaryBoxHeight = Math.max(categoryBoxHeight, totalBoxHeight)

        // 1. LEFT BOX: RESUMEN POR CATEGORÍAS
        val leftBoxRight = 275f
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#F8FAFC")
        canvas1.drawRoundRect(RectF(30f, yPos, leftBoxRight, yPos + summaryBoxHeight), 8f, 8f, paint)

        paint.color = Color.parseColor("#E2E8F0")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas1.drawRoundRect(RectF(30f, yPos, leftBoxRight, yPos + summaryBoxHeight), 8f, 8f, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 10f
        paint.isFakeBoldText = true
        canvas1.drawText("RESUMEN POR CATEGORÍAS", 40f, yPos + 20f, paint)

        paint.color = Color.parseColor("#CBD5E1")
        paint.strokeWidth = 0.8f
        canvas1.drawLine(40f, yPos + 26f, leftBoxRight - 10f, yPos + 26f, paint)

        var catY = yPos + 42f
        if (categoryTotals.isEmpty()) {
            paint.color = Color.parseColor("#64748B")
            paint.textSize = 9.5f
            paint.isFakeBoldText = false
            canvas1.drawText("Sin gastos registrados", 40f, catY, paint)
        } else {
            for ((catName, catSum) in categoryTotals) {
                paint.color = Color.parseColor("#334155")
                paint.textSize = 9.5f
                paint.isFakeBoldText = false
                canvas1.drawText(catName.take(18), 40f, catY, paint)

                paint.isFakeBoldText = true
                paint.color = Color.parseColor("#0F172A")
                paint.textAlign = Paint.Align.RIGHT
                canvas1.drawText(currencyFormat.format(catSum), leftBoxRight - 12f, catY, paint)
                paint.textAlign = Paint.Align.LEFT
                catY += 18f
            }
        }

        // 2. RIGHT BOX: RESUMEN Y SALDO FINAL DE RENDICIÓN
        val rightBoxLeft = 290f
        val rightBoxRight = pageWidth - 30f
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#F8FAFC")
        canvas1.drawRoundRect(RectF(rightBoxLeft, yPos, rightBoxRight, yPos + summaryBoxHeight), 8f, 8f, paint)

        paint.color = Color.parseColor("#E2E8F0")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas1.drawRoundRect(RectF(rightBoxLeft, yPos, rightBoxRight, yPos + summaryBoxHeight), 8f, 8f, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 10f
        paint.isFakeBoldText = true
        canvas1.drawText("RESUMEN DE LIQUIDACIÓN", rightBoxLeft + 12f, yPos + 20f, paint)

        paint.color = Color.parseColor("#CBD5E1")
        paint.strokeWidth = 0.8f
        canvas1.drawLine(rightBoxLeft + 10f, yPos + 26f, rightBoxRight - 10f, yPos + 26f, paint)

        var sumY = yPos + 42f
        paint.color = Color.parseColor("#334155")
        paint.textSize = 9.5f
        paint.isFakeBoldText = false
        canvas1.drawText("Total Gastos Realizados:", rightBoxLeft + 12f, sumY, paint)

        paint.isFakeBoldText = true
        paint.color = Color.parseColor("#0F172A")
        paint.textAlign = Paint.Align.RIGHT
        canvas1.drawText(currencyFormat.format(claimWithItems.totalAmount), rightBoxRight - 12f, sumY, paint)
        paint.textAlign = Paint.Align.LEFT

        sumY += 18f

        if (claim.hasAdvance || claim.advanceAmount > 0) {
            paint.color = Color.parseColor("#334155")
            paint.textSize = 9.5f
            paint.isFakeBoldText = false
            canvas1.drawText("Fondo Entregado por Rendir:", rightBoxLeft + 12f, sumY, paint)

            paint.isFakeBoldText = true
            paint.color = Color.parseColor("#0F172A")
            paint.textAlign = Paint.Align.RIGHT
            canvas1.drawText(currencyFormat.format(claim.advanceAmount), rightBoxRight - 12f, sumY, paint)
            paint.textAlign = Paint.Align.LEFT

            sumY += 20f
            paint.color = Color.parseColor("#CBD5E1")
            paint.strokeWidth = 0.8f
            canvas1.drawLine(rightBoxLeft + 10f, sumY - 12f, rightBoxRight - 10f, sumY - 12f, paint)

            val balance = claimWithItems.totalAmount - claim.advanceAmount
            if (balance > 0) {
                paint.color = Color.parseColor("#16A34A") // Green for reimbursement to employee
                paint.textSize = 9.5f
                paint.isFakeBoldText = true
                canvas1.drawText("SALDO A FAVOR TRABAJADOR:", rightBoxLeft + 12f, sumY, paint)

                paint.textAlign = Paint.Align.RIGHT
                canvas1.drawText(currencyFormat.format(balance), rightBoxRight - 12f, sumY, paint)
                paint.textAlign = Paint.Align.LEFT
            } else if (balance < 0) {
                paint.color = Color.parseColor("#DC2626") // Red for money due to company
                paint.textSize = 9.5f
                paint.isFakeBoldText = true
                canvas1.drawText("SALDO A FAVOR EMPRESA:", rightBoxLeft + 12f, sumY, paint)

                paint.textAlign = Paint.Align.RIGHT
                canvas1.drawText(currencyFormat.format(-balance), rightBoxRight - 12f, sumY, paint)
                paint.textAlign = Paint.Align.LEFT
            } else {
                paint.color = Color.parseColor("#0284C7")
                paint.textSize = 9.5f
                paint.isFakeBoldText = true
                canvas1.drawText("SALDO FINAL:", rightBoxLeft + 12f, sumY, paint)

                paint.textAlign = Paint.Align.RIGHT
                canvas1.drawText("$0 (CALZADO)", rightBoxRight - 12f, sumY, paint)
                paint.textAlign = Paint.Align.LEFT
            }
        } else {
            sumY += 10f
            paint.color = Color.parseColor("#CBD5E1")
            paint.strokeWidth = 0.8f
            canvas1.drawLine(rightBoxLeft + 10f, sumY - 12f, rightBoxRight - 10f, sumY - 12f, paint)

            paint.color = Color.parseColor("#16A34A")
            paint.textSize = 9.5f
            paint.isFakeBoldText = true
            canvas1.drawText("SALDO A FAVOR TRABAJADOR:", rightBoxLeft + 12f, sumY, paint)

            paint.textAlign = Paint.Align.RIGHT
            canvas1.drawText(currencyFormat.format(claimWithItems.totalAmount), rightBoxRight - 12f, sumY, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        // Signatures Block
        val sigY = pageHeight - 100f
        paint.color = Color.parseColor("#94A3B8")
        paint.strokeWidth = 1f
        canvas1.drawLine(50f, sigY, 220f, sigY, paint)
        canvas1.drawLine(pageWidth - 220f, sigY, pageWidth - 50f, sigY, paint)

        paint.color = Color.parseColor("#475569")
        paint.textSize = 10f
        paint.textAlign = Paint.Align.CENTER
        canvas1.drawText("Firma Rendidor / Solicitante", 135f, sigY + 18f, paint)
        canvas1.drawText("Firma Aprobador / Finanzas", pageWidth - 135f, sigY + 18f, paint)

        pdfDocument.finishPage(page1)

        // --- PAGE 2+: Annex with Embedded Receipt Photos ---
        val itemsWithImages = items.filter { !it.imageUri.isNullOrEmpty() }
        if (itemsWithImages.isNotEmpty()) {
            var currentPageNum = 2
            var imageIndex = 0

            while (imageIndex < itemsWithImages.size) {
                val pageInfoImg = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageNum).create()
                val pageImg = pdfDocument.startPage(pageInfoImg)
                val canvasImg = pageImg.canvas

                // Header for Annex
                paint.color = Color.parseColor("#0F172A")
                canvasImg.drawRect(0f, 0f, pageWidth.toFloat(), 60f, paint)

                paint.color = Color.WHITE
                paint.textSize = 14f
                paint.isFakeBoldText = true
                paint.textAlign = Paint.Align.LEFT
                canvasImg.drawText("ANEXO DE BOLETAS Y RESPALDOS FOTOGRÁFICOS", 30f, 38f, paint)

                var imgY = 70f
                // Render up to 2 receipt images per annex page (half page / media hoja each)
                for (i in 0 until 2) {
                    if (imageIndex >= itemsWithImages.size) break

                    val item = itemsWithImages[imageIndex]
                    val bitmap = loadBitmapFromUri(item.imageUri)

                    if (bitmap != null) {
                        val imgCardPaint = Paint().apply {
                            isAntiAlias = true
                            isFilterBitmap = true
                            isDither = true
                        }

                        val cardHeight = 370f

                        // Container Card
                        imgCardPaint.color = Color.parseColor("#F8FAFC")
                        canvasImg.drawRoundRect(RectF(25f, imgY, pageWidth - 25f, imgY + cardHeight), 12f, 12f, imgCardPaint)

                        imgCardPaint.color = Color.parseColor("#CBD5E1")
                        imgCardPaint.style = Paint.Style.STROKE
                        imgCardPaint.strokeWidth = 1f
                        canvasImg.drawRoundRect(RectF(25f, imgY, pageWidth - 25f, imgY + cardHeight), 12f, 12f, imgCardPaint)
                        imgCardPaint.style = Paint.Style.FILL

                        // Item Info Lines
                        imgCardPaint.color = Color.parseColor("#0F172A")
                        imgCardPaint.textSize = 12f
                        imgCardPaint.isFakeBoldText = true
                        canvasImg.drawText("Boleta / Comprobante #${imageIndex + 1}: ${item.supplier} (${item.docType} ${item.docNumber})", 40f, imgY + 24f, imgCardPaint)

                        imgCardPaint.textSize = 10f
                        imgCardPaint.color = Color.parseColor("#0284C7")
                        val itemDateStr = dateFormat.format(Date(item.dateMillis))
                        val notesPart = if (item.notes.isNotBlank()) " | Obs: ${item.notes}" else ""
                        canvasImg.drawText("Monto: ${currencyFormat.format(item.amount)} | Fecha: $itemDateStr | Cat: ${item.category}$notesPart", 40f, imgY + 42f, imgCardPaint)

                        // Render Image at Full Bitmap Resolution onto PDF Canvas (Media Hoja size)
                        val maxImgW = 515f
                        val maxImgH = 305f
                        val scale = Math.min(maxImgW / bitmap.width.toFloat(), maxImgH / bitmap.height.toFloat())
                        val scaledW = Math.max(1f, bitmap.width.toFloat() * scale)
                        val scaledH = Math.max(1f, bitmap.height.toFloat() * scale)

                        val imgLeft = (pageWidth - scaledW) / 2f
                        val imgTop = (imgY + 52f) + (maxImgH - scaledH) / 2f
                        val destRect = RectF(imgLeft, imgTop, imgLeft + scaledW, imgTop + scaledH)

                        // Draw source bitmap directly to PDF destination rect preserving max detail
                        canvasImg.drawBitmap(bitmap, null, destRect, imgCardPaint)
                    }

                    imgY += 382f
                    imageIndex++
                }

                pdfDocument.finishPage(pageImg)
                currentPageNum++
            }
        }

        // Save PDF File
        val pdfFile = File(context.cacheDir, "Rendicion_${claim.claimNumber.replace("-", "_")}.pdf")
        val outputStream = FileOutputStream(pdfFile)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        outputStream.close()

        return pdfFile
    }

    private fun loadBitmapFromUri(uriStr: String?): Bitmap? {
        if (uriStr.isNullOrEmpty()) return null
        return try {
            val file = File(uriStr)
            if (file.exists()) {
                val targetMaxDim = 1024
                val boundsOptions = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeFile(file.absolutePath, boundsOptions)

                val sampleSize = ImageUtils.calculateInSampleSize(boundsOptions, targetMaxDim, targetMaxDim)

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions) ?: return null
                ImageUtils.scaleBitmapIfNeeded(decoded, targetMaxDim)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getFileUri(context: Context, file: File) =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return listOf("-")
        val words = cleanText.split("\\s+".toRegex())
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            if (currentLine.isEmpty()) {
                currentLine.append(word)
            } else {
                val testLine = "$currentLine $word"
                if (paint.measureText(testLine) <= maxWidth) {
                    currentLine.append(" ").append(word)
                } else {
                    lines.add(currentLine.toString())
                    currentLine = StringBuilder(word)
                }
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return if (lines.isEmpty()) listOf("-") else lines
    }
}
