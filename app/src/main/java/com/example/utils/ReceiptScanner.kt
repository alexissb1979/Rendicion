package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern
import kotlin.coroutines.resume

data class ScannedReceiptData(
    val supplier: String? = null,
    val docType: String? = null, // "Boleta", "Factura", "Voucher", "Otro"
    val docNumber: String? = null,
    val amount: Double? = null,
    val taxAmount: Double? = null,
    val category: String? = null, // "Alimentación", "Transporte", "Combustible", "Alojamiento", "Peajes", "Materiales", "Otros"
    val notes: String? = null,
    val dateMillis: Long? = null,
    val rawText: String? = null
)

object ReceiptScanner {

    private const val TAG = "ReceiptScanner"

    suspend fun scanReceipt(context: Context, imagePathOrUri: String): ScannedReceiptData = withContext(Dispatchers.IO) {
        val bitmap = loadBitmap(context, imagePathOrUri) ?: return@withContext ScannedReceiptData()

        // 1. Perform Local ML Kit Text Recognition
        val rawText = performMlKitOcr(bitmap)
        Log.d(TAG, "ML Kit OCR Raw Text:\n$rawText")

        // 2. Initial Heuristic / Regex Extraction from OCR Text
        var parsedData = parseReceiptText(rawText)

        // 3. Try Gemini AI Vision API if key is present for even higher accuracy
        val apiKey = try { BuildConfig.GEMINI_API_KEY } catch (e: Throwable) { "" }
        if (!apiKey.isNullOrBlank() && apiKey != "MY_GEMINI_API_KEY" && apiKey != "null") {
            try {
                val aiData = queryGeminiVision(bitmap, apiKey)
                if (aiData != null) {
                    parsedData = mergeData(parsedData, aiData)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gemini API failed, falling back to ML Kit OCR", e)
            }
        }

        parsedData.copy(rawText = rawText)
    }

    private suspend fun performMlKitOcr(bitmap: Bitmap): String = suspendCancellableCoroutine { continuation ->
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    if (continuation.isActive) {
                        continuation.resume(visionText.text)
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "ML Kit Text Recognition error", e)
                    if (continuation.isActive) {
                        continuation.resume("")
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start ML Kit OCR", e)
            if (continuation.isActive) {
                continuation.resume("")
            }
        }
    }

    fun parseReceiptText(text: String): ScannedReceiptData {
        if (text.isBlank()) return ScannedReceiptData()

        val lines = text.split("\n").map { it.trim() }.filter { it.isNotBlank() }
        val upperText = text.uppercase(Locale.ROOT)

        // --- Supplier Extraction ---
        var supplier: String? = null
        val commonKnownSuppliers = listOf(
            "COPEC", "SHELL", "PETROBRAS", "SODIMAC", "EASY", "LIDER", "JUMBO",
            "SANTA ISABEL", "UNIMARC", "SERVIPAG", "MCDONALDS", "STARBUCKS",
            "AUTOPISTA", "RUTA DEL MAIPO", "SABA", "AUTOPISTA CENTRAL", "COSTANERA NORTE",
            "OK MARKET", "OXXO", "PRONTO", "SPAZIO"
        )

        for (known in commonKnownSuppliers) {
            if (upperText.contains(known)) {
                supplier = known
                break
            }
        }

        if (supplier == null) {
            // Take first line that looks like a brand name (not generic headers)
            val ignoreHeaders = listOf("BOLETA", "FACTURA", "RUT", "FECHA", "BIENVENIDO", "SECTOR", "TICKET", "COMPROBANTE")
            for (line in lines.take(5)) {
                val upperLine = line.uppercase(Locale.ROOT)
                if (ignoreHeaders.none { upperLine.contains(it) } && line.length in 3..35) {
                    supplier = line
                    break
                }
            }
        }

        // --- Document Type Extraction ---
        val docType = when {
            upperText.contains("FACTURA") -> "Factura"
            upperText.contains("BOLETA") -> "Boleta"
            upperText.contains("VOUCHER") || upperText.contains("TRANSBANK") || upperText.contains("COMPROBANTE") -> "Voucher"
            else -> "Boleta"
        }

        // --- Document Number Extraction ---
        var docNumber: String? = null
        val docNumRegex = Pattern.compile("(?:N°|NO\\.?|FOLIO|BOLETA|FACTURA|TICKET|NUMERO)[:\\s]*([A-Z0-9\\-]{3,15})")
        val matcher = docNumRegex.matcher(upperText)
        if (matcher.find()) {
            docNumber = matcher.group(1)
        } else {
            // Fallback scan for isolated numbers on lines with "N°"
            for (line in lines) {
                if (line.contains("N°") || line.uppercase(Locale.ROOT).contains("FOLIO")) {
                    val digits = line.replace(Regex("[^0-9]"), "")
                    if (digits.length in 3..10) {
                        docNumber = digits
                        break
                    }
                }
            }
        }

        // --- Total Amount & Tax Extraction ---
        var amount: Double? = null
        var taxAmount: Double? = null

        // Regex for monetary values e.g. $12.345, $ 12345, 12,345
        val amountRegex = Pattern.compile("(?:TOTAL|MONTO|VALOR|PAGO|SUMA)[:\\s]*\\$?[:\\s]*([0-9]{1,3}(?:[.,\\s][0-9]{3})*|[0-9]+)")
        val amountMatcher = amountRegex.matcher(upperText)
        if (amountMatcher.find()) {
            val matchedStr = amountMatcher.group(1)?.replace(Regex("[.,\\s]"), "") ?: ""
            amount = matchedStr.toDoubleOrNull()
        }

        // Fallback amount: find maximum numeric dollar amount on lines with "$" or "TOTAL"
        if (amount == null || amount <= 0) {
            var maxFound = 0.0
            val numberPattern = Pattern.compile("\\$?[:\\s]*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{3,7})")
            for (line in lines) {
                if (line.contains("$") || line.uppercase().contains("TOTAL")) {
                    val m = numberPattern.matcher(line)
                    while (m.find()) {
                        val numStr = m.group(1)?.replace(Regex("[.,\\s]"), "") ?: ""
                        val parsedNum = numStr.toDoubleOrNull() ?: 0.0
                        if (parsedNum in 500.0..5000000.0 && parsedNum > maxFound) {
                            maxFound = parsedNum
                        }
                    }
                }
            }
            if (maxFound > 0) {
                amount = maxFound
            }
        }

        // Tax / IVA detection
        val taxRegex = Pattern.compile("(?:IVA|IMPUESTO|19%)[:\\s]*\\$?[:\\s]*([0-9]{1,3}(?:[.,\\s][0-9]{3})*|[0-9]+)")
        val taxMatcher = taxRegex.matcher(upperText)
        if (taxMatcher.find()) {
            val taxStr = taxMatcher.group(1)?.replace(Regex("[.,\\s]"), "") ?: ""
            taxAmount = taxStr.toDoubleOrNull()
        }

        if (taxAmount == null && amount != null && amount > 0) {
            taxAmount = (amount * 0.1605).toInt().toDouble() // Default Chile 19% IVA portion
        }

        // --- Category Classification ---
        val category = when {
            upperText.contains("ESTACIONAMIENTO") || upperText.contains("PARKING") || upperText.contains("AUTOOPERADA") || upperText.contains("SABA") || upperText.contains("PARK") -> "Estacionamientos"

            upperText.contains("COPEC") || upperText.contains("SHELL") || upperText.contains("PETROBRAS") ||
                    upperText.contains("COMBUSTIBLE") || upperText.contains("GASOLINA") || upperText.contains("DIESEL") || upperText.contains("BENZINA") -> "Combustible"

            upperText.contains("PEAJE") || upperText.contains("AUTOPISTA") || upperText.contains("TAG") || upperText.contains("RUTA") -> "Peajes"

            upperText.contains("RESTAURANTE") || upperText.contains("REST ") || upperText.contains("CAFETERIA") ||
                    upperText.contains("ALMUERZO") || upperText.contains("MENU") || upperText.contains("FOOD") ||
                    upperText.contains("MCDONALDS") || upperText.contains("STARBUCKS") || upperText.contains("COMIDA") -> "Alimentación"

            upperText.contains("HOTEL") || upperText.contains("HOSTAL") || upperText.contains("LODGING") || upperText.contains("ALOJAMIENTO") -> "Alojamiento"

            upperText.contains("SODIMAC") || upperText.contains("EASY") || upperText.contains("FERRETERIA") || upperText.contains("MATERIAL") -> "Materiales"

            upperText.contains("UBER") || upperText.contains("CABIFY") || upperText.contains("PASAJE") || upperText.contains("BUS") || upperText.contains("METRO") -> "Transporte"

            else -> "Otros"
        }

        // --- Date Extraction ---
        var dateMillis: Long? = null
        val dateRegex = Pattern.compile("([0-3]?[0-9])[/\\-]([0-1]?[0-9])[/\\-](20[2-9][0-9]|[0-9]{2})")
        val dateMatcher = dateRegex.matcher(text)
        if (dateMatcher.find()) {
            val day = dateMatcher.group(1)
            val month = dateMatcher.group(2)
            var year = dateMatcher.group(3) ?: ""
            if (year.length == 2) year = "20$year"

            val dateStr = "$day/$month/$year"
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            try {
                dateMillis = sdf.parse(dateStr)?.time
            } catch (e: Exception) {
                Log.w(TAG, "Failed parsing date: $dateStr")
            }
        }

        // --- Purchase Description / Items Extraction for Notes ---
        val detectedItems = mutableListOf<String>()
        val ignoreKeywords = listOf(
            "TOTAL", "SUBTOTAL", "IVA", "CAMBIO", "EFECTIVO", "TARJETA", "TRANSBANK", "VOUCHER",
            "BOLETA", "FACTURA", "RUT", "FECHA", "HORA", "R.U.T", "GRACIAS", "CAJA", "CAJERO",
            "ATENDIDO", "SANTIAGO", "CHILE", "TEL", "DIRECCION", "SUCURSAL", "DOCUMENTO", "CLIENTE",
            "VALOR", "PAGO", "SENOR", "SEÑOR", "GIRO", "NETO", "EXENTO", "IMPORTE", "DESCUENTO",
            "TICKET", "SOCIOS", "BIENVENIDO", "TIPO", "ORIGINAL", "COPIA", "ELECTRONICA", "PAGADO"
        )

        for (line in lines) {
            val upperLine = line.uppercase(Locale.ROOT)
            if (ignoreKeywords.none { upperLine.contains(it) } && line.length in 4..45) {
                if (!line.matches(Regex("^[0-9\\s\\.,\\$/\\:-]+$"))) {
                    if (supplier == null || !upperLine.contains(supplier.uppercase(Locale.ROOT))) {
                        detectedItems.add(line)
                        if (detectedItems.size >= 2) break
                    }
                }
            }
        }

        val notes = when {
            supplier != null && category != "Otros" -> "Resumen: $category en $supplier"
            detectedItems.isNotEmpty() -> "Resumen: " + detectedItems.first().take(35)
            supplier != null -> "Gasto en $supplier"
            else -> "Resumen de compra según comprobante"
        }

        return ScannedReceiptData(
            supplier = supplier,
            docType = docType,
            docNumber = docNumber,
            amount = amount,
            taxAmount = taxAmount,
            category = category,
            notes = notes,
            dateMillis = dateMillis
        )
    }

    private fun queryGeminiVision(bitmap: Bitmap, apiKey: String): ScannedReceiptData? {
        try {
            val base64Image = bitmapToBase64(bitmap)

            val prompt = """
                Analiza esta foto de boleta/factura/recibo/comprobante de gasto y responde EXCLUSIVAMENTE con un JSON válido sin Markdown con esta estructura:
                {
                  "supplier": "Nombre de la empresa o proveedor",
                  "docType": "Boleta" o "Factura" o "Voucher" o "Otro",
                  "docNumber": "Número de folio o boleta",
                  "amount": 12500,
                  "category": "Alimentación" o "Transporte" o "Combustible" o "Alojamiento" o "Peajes" o "Estacionamientos" o "Materiales" u "Otros",
                  "notes": "Un RESUMEN breve y conciso del contenido general del documento o lo que se compró (por ejemplo: 'Consumo de restaurante', 'Combustible diésel', 'Estacionamiento por horas', 'Artículos e insumos de oficina'). NO incluyas un listado largo ni detallado de múltiples productos; sólo resume el concepto general en pocas palabras."
                }
            """.trimIndent()

            val jsonPayload = JSONObject().apply {
                put("contents", org.json.JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", org.json.JSONArray().apply {
                            put(JSONObject().apply { put("text", prompt) })
                            put(JSONObject().apply {
                                put("inlineData", JSONObject().apply {
                                    put("mimeType", "image/jpeg")
                                    put("data", base64Image)
                                })
                            })
                        })
                    })
                })
            }

            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 15000
                readTimeout = 15000
                doOutput = true
            }

            conn.outputStream.use { os ->
                os.write(jsonPayload.toString().toByteArray(Charsets.UTF_8))
            }

            if (conn.responseCode == 200) {
                val respString = conn.inputStream.bufferedReader().use { it.readText() }
                val rootObj = JSONObject(respString)
                val candidates = rootObj.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val contentObj = firstCandidate.optJSONObject("content")
                    val parts = contentObj?.optJSONArray("parts")
                    val textResp = parts?.optJSONObject(0)?.optString("text") ?: ""

                    // Clean JSON string
                    val cleanJson = textResp.replace("```json", "").replace("```", "").trim()
                    val json = JSONObject(cleanJson)

                    return ScannedReceiptData(
                        supplier = json.optString("supplier").takeIf { it.isNotBlank() },
                        docType = json.optString("docType").takeIf { it.isNotBlank() },
                        docNumber = json.optString("docNumber").takeIf { it.isNotBlank() },
                        amount = if (json.has("amount")) json.optDouble("amount") else null,
                        taxAmount = if (json.has("taxAmount")) json.optDouble("taxAmount") else null,
                        category = json.optString("category").takeIf { it.isNotBlank() },
                        notes = json.optString("notes").takeIf { it.isNotBlank() }
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling Gemini Vision API", e)
        }
        return null
    }

    private fun mergeData(base: ScannedReceiptData, ai: ScannedReceiptData): ScannedReceiptData {
        return ScannedReceiptData(
            supplier = ai.supplier ?: base.supplier,
            docType = ai.docType ?: base.docType,
            docNumber = ai.docNumber ?: base.docNumber,
            amount = ai.amount ?: base.amount,
            taxAmount = ai.taxAmount ?: base.taxAmount,
            category = ai.category ?: base.category,
            notes = ai.notes ?: base.notes,
            dateMillis = ai.dateMillis ?: base.dateMillis
        )
    }

    private fun loadBitmap(context: Context, pathOrUri: String): Bitmap? {
        return try {
            val file = File(pathOrUri)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed loading bitmap from $pathOrUri", e)
            null
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
        val byteArray = stream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }
}
