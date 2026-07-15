package com.example.personalaccountant.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Result of scanning a receipt/invoice.
 */
data class ReceiptScanResult(
    val merchant: String,
    val amount: Double?,
    val type: String,       // "EXPENSE" or "INCOME"
    val category: String,
    val rawText: String,
    val confidence: ScanConfidence
)

data class BankMovementScanResult(
    val date: String,
    val description: String,
    val amount: Double,
    val type: String,
    val category: String
)

enum class ScanConfidence { HIGH, MEDIUM, LOW }

/**
 * Dual-mode receipt scanner.
 * - If a Gemini API key is configured: uses Gemini Vision for intelligent extraction.
 * - Otherwise: uses ML Kit OCR (on-device, no internet) with rule-based extraction.
 */
object ReceiptScanner {

    private const val TAG = "ReceiptScanner"
    private const val GEMINI_INTERACTIONS_URL = "https://generativelanguage.googleapis.com/v1beta/interactions"
    private const val GEMINI_MODEL = "gemini-3.5-flash"

    /**
     * Main entry point. Loads the image from [uri] and runs the best available scan.
     */
    suspend fun scan(context: Context, uri: Uri, geminiApiKey: String?): ReceiptScanResult {
        val bitmap = loadBitmap(context, uri)
            ?: return ReceiptScanResult("Factura", null, "EXPENSE", "General", "", ScanConfidence.LOW)

        // Try Gemini first if we have a key
        if (!geminiApiKey.isNullOrBlank()) {
            try {
                return scanWithGemini(bitmap, geminiApiKey)
            } catch (e: Exception) {
                Log.w(TAG, "Gemini scan failed, falling back to ML Kit: ${e.message}")
            }
        }

        // ML Kit fallback
        return scanWithMlKit(context, bitmap)
    }

    suspend fun scanBankStatement(
        context: Context,
        uri: Uri,
        geminiApiKey: String?
    ): List<BankMovementScanResult> {
        val bitmap = loadBitmap(context, uri)
            ?: throw IllegalStateException("No se pudo leer la imagen")

        if (geminiApiKey.isNullOrBlank()) {
            throw IllegalStateException("Configura Gemini para importar varios movimientos desde imagen")
        }

        return scanBankStatementWithGemini(bitmap, geminiApiKey)
    }

    // ---------------------------------------------------------------------------
    // Gemini Vision mode
    // ---------------------------------------------------------------------------
    private suspend fun scanWithGemini(bitmap: Bitmap, apiKey: String): ReceiptScanResult {
        return withContext(Dispatchers.IO) {
            val prompt = """
                Analiza esta imagen de factura o recibo de compra.
                Extrae la siguiente informacion y responde UNICAMENTE en formato JSON valido sin markdown:
                {
                  "merchant": "nombre del negocio o comercio",
                  "amount": 0.00,
                  "type": "EXPENSE o INCOME",
                  "category": "una categoria apropiada como: Alimentacion, Transporte, Entretenimiento, Salud, Hogar, Ropa, Educacion, Servicios, General"
                }
                
                Reglas:
                - "amount" debe ser el TOTAL FINAL a pagar (numero sin simbolo de moneda)
                - "type" es EXPENSE para compras/gastos, INCOME si es un recibo de pago recibido
                - Si no encuentras un campo, usa valores por defecto razonables
                - Responde SOLO el JSON, sin texto adicional
            """.trimIndent()

            val imageBase64 = bitmap.toJpegBase64()
            val requestBody = JSONObject()
                .put("model", GEMINI_MODEL)
                .put(
                    "input",
                    JSONArray()
                        .put(JSONObject().put("type", "text").put("text", prompt))
                        .put(
                            JSONObject()
                                .put("type", "image")
                                .put("data", imageBase64)
                                .put("mime_type", "image/jpeg")
                        )
                )

            val response = postGeminiInteraction(apiKey, requestBody)
            val jsonText = response.extractGeminiText().toJsonObjectText()

            val json = JSONObject(jsonText)
            ReceiptScanResult(
                merchant = json.optString("merchant", "Comercio"),
                amount = json.optDouble("amount", 0.0).takeIf { it > 0 },
                type = json.optString("type", "EXPENSE").uppercase().let {
                    if (it.contains("INCOME")) "INCOME" else "EXPENSE"
                },
                category = json.optString("category", "General"),
                rawText = jsonText,
                confidence = ScanConfidence.HIGH
            )
        }
    }

    private suspend fun scanBankStatementWithGemini(
        bitmap: Bitmap,
        apiKey: String
    ): List<BankMovementScanResult> {
        return withContext(Dispatchers.IO) {
            val prompt = """
                Analiza esta imagen de un estado de cuenta o lista de movimientos bancarios.
                Extrae TODAS las filas de movimientos reales. Ignora encabezados, totales, saldos, numeros de pagina y filas vacias.

                Responde UNICAMENTE en JSON valido sin markdown con este formato:
                {
                  "transactions": [
                    {
                      "date": "YYYY-MM-DD",
                      "description": "descripcion limpia del comercio o transferencia",
                      "amount": 0.00,
                      "type": "EXPENSE o INCOME",
                      "category": "Alimentacion, Transporte, Servicios, Transferencia, Entretenimiento, Salud, Compras, Retiros, General"
                    }
                  ]
                }

                Reglas:
                - Si la fila tiene monto en Salidas, usa type EXPENSE.
                - Si la fila tiene monto en Entradas, usa type INCOME.
                - Usa siempre el monto positivo, sin simbolo de moneda.
                - Si la fecha viene como dd/MM/yyyy, conviertela a YYYY-MM-DD.
                - Conserva transferencias, depositos, retiros y compras como movimientos separados.
                - No incluyas la fila TOTAL.
                - No inventes movimientos que no aparezcan claramente.
            """.trimIndent()

            val requestBody = JSONObject()
                .put("model", GEMINI_MODEL)
                .put(
                    "input",
                    JSONArray()
                        .put(JSONObject().put("type", "text").put("text", prompt))
                        .put(
                            JSONObject()
                                .put("type", "image")
                                .put("data", bitmap.toJpegBase64())
                                .put("mime_type", "image/jpeg")
                        )
                )

            val response = postGeminiInteraction(apiKey, requestBody)
            val json = JSONObject(response.extractGeminiText().toJsonObjectText())
            val transactions = json.optJSONArray("transactions") ?: JSONArray()
            buildList {
                for (index in 0 until transactions.length()) {
                    val item = transactions.optJSONObject(index) ?: continue
                    val amount = item.optDouble("amount", 0.0)
                    if (amount <= 0.0) continue

                    val type = item.optString("type", "EXPENSE").uppercase().let {
                        if (it.contains("INCOME")) "INCOME" else "EXPENSE"
                    }
                    add(
                        BankMovementScanResult(
                            date = item.optString("date"),
                            description = item.optString("description", "Movimiento bancario"),
                            amount = amount,
                            type = type,
                            category = item.optString("category", "General").ifBlank { "General" }
                        )
                    )
                }
            }
        }
    }

    // ---------------------------------------------------------------------------
    // ML Kit on-device OCR mode
    // ---------------------------------------------------------------------------
    private suspend fun scanWithMlKit(context: Context, bitmap: Bitmap): ReceiptScanResult {
        val rawText = extractTextWithMlKit(context, bitmap)

        Log.d(TAG, "ML Kit extracted text:\n$rawText")

        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }

        val merchant = extractMerchant(lines)
        val amount = extractTotalAmount(lines)
        val type = inferType(lines)
        val category = inferCategory(lines)

        return ReceiptScanResult(
            merchant = merchant,
            amount = amount,
            type = type,
            category = category,
            rawText = rawText,
            confidence = if (amount != null) ScanConfidence.MEDIUM else ScanConfidence.LOW
        )
    }

    private suspend fun extractTextWithMlKit(context: Context, bitmap: Bitmap): String {
        return suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { result -> cont.resume(result.text) }
                .addOnFailureListener { e -> cont.resumeWithException(e) }
        }
    }

    /**
     * Extract merchant name: usually the first 1-3 non-numeric lines.
     */
    private fun extractMerchant(lines: List<String>): String {
        val candidateLines = lines
            .take(5)
            .filter { line ->
                line.length > 3 &&
                !line.matches(Regex("^[\\d,\\.\\s]+$")) &&
                !line.contains(Regex("(?i)ruc|cedula|fecha|hora|cajero|caja|ticket|recibo|factura|nro|#|tel|www"))
            }
        return candidateLines.firstOrNull() ?: "Comercio"
    }

    /**
     * Find the total amount. Looks for keywords like "total", "monto", "a pagar", etc.
     * and takes the largest number associated with them.
     */
    private fun extractTotalAmount(lines: List<String>): Double? {
        val totalKeywords = listOf("total", "monto", "a pagar", "importe", "subtotal", "gran total", "amount due")
        val numberRegex = Regex("[\\d,\\.]+")

        // 1. First pass: look for lines containing total-related keywords
        for (line in lines) {
            val lower = line.lowercase()
            if (totalKeywords.any { lower.contains(it) }) {
                val numbers = numberRegex.findAll(line)
                    .map { it.value.replace(",", "").toDoubleOrNull() }
                    .filterNotNull()
                    .filter { it > 0 }
                    .toList()
                if (numbers.isNotEmpty()) {
                    return numbers.max()
                }
            }
        }

        // 2. Fallback: return the largest number found in the document (likely the total)
        return lines.flatMap { line ->
            numberRegex.findAll(line)
                .map { it.value.replace(",", "").toDoubleOrNull() }
                .filterNotNull()
                .filter { it > 0 && it < 10_000_000 } // sanity range
                .toList()
        }.maxOrNull()
    }

    /**
     * Infer if this is an expense or income based on keywords.
     */
    private fun inferType(lines: List<String>): String {
        val text = lines.joinToString(" ").lowercase()
        val incomeKeywords = listOf("pago recibido", "abono", "deposito", "credito", "ingreso", "recibido de")
        return if (incomeKeywords.any { text.contains(it) }) "INCOME" else "EXPENSE"
    }

    /**
     * Infer the spending category from the receipt text.
     */
    private fun inferCategory(lines: List<String>): String {
        val text = lines.joinToString(" ").lowercase()
        return when {
            text.containsAny("restaurante", "comida", "almuerzo", "cena", "burger", "pizza", "soda", "café", "cafe") -> "Alimentación"
            text.containsAny("farmacia", "medicamento", "clinica", "doctor", "hospital", "salud") -> "Salud"
            text.containsAny("uber", "taxi", "gasolina", "combustible", "peaje", "autobus", "bus") -> "Transporte"
            text.containsAny("cine", "entretenimiento", "teatro", "deporte", "gym") -> "Entretenimiento"
            text.containsAny("supermercado", "mercado", "walmart", "pali", "buen precio", "perimercados") -> "Supermercado"
            text.containsAny("ropa", "tienda", "moda", "calzado", "zapatos") -> "Ropa"
            text.containsAny("luz", "agua", "internet", "telefono", "cable", "electricidad") -> "Servicios"
            text.containsAny("libro", "universidad", "colegio", "escuela", "curso") -> "Educación"
            else -> "General"
        }
    }

    private fun String.containsAny(vararg keywords: String): Boolean =
        keywords.any { this.contains(it) }

    private fun loadBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading bitmap: ${e.message}")
            null
        }
    }

    private fun Bitmap.toJpegBase64(): String {
        val output = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 85, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }

    private fun postGeminiInteraction(apiKey: String, requestBody: JSONObject): JSONObject {
        val connection = (URL(GEMINI_INTERACTIONS_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", apiKey.trim())
        }

        connection.outputStream.use { output ->
            output.write(requestBody.toString().toByteArray(Charsets.UTF_8))
        }

        val responseCode = connection.responseCode
        val responseText = if (responseCode in 200..299) {
            connection.inputStream.bufferedReader().use { it.readText() }
        } else {
            connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        }
        connection.disconnect()

        if (responseCode !in 200..299) {
            val message = runCatching {
                JSONObject(responseText).optJSONObject("error")?.optString("message")
            }.getOrNull().takeUnless { it.isNullOrBlank() } ?: "HTTP $responseCode"
            throw IllegalStateException(message)
        }

        return JSONObject(responseText)
    }

    private fun JSONObject.extractGeminiText(): String {
        optString("output_text").takeIf { it.isNotBlank() }?.let { return it }
        optString("outputText").takeIf { it.isNotBlank() }?.let { return it }

        val collectedText = mutableListOf<String>()
        collectTextValues(this, collectedText)
        return collectedText.lastOrNull { it.isNotBlank() }
            ?: throw IllegalStateException("Empty Gemini response")
    }

    private fun collectTextValues(value: Any?, output: MutableList<String>) {
        when (value) {
            is JSONObject -> {
                value.optString("text").takeIf { it.isNotBlank() }?.let(output::add)
                value.keys().forEach { key -> collectTextValues(value.opt(key), output) }
            }
            is JSONArray -> {
                for (index in 0 until value.length()) {
                    collectTextValues(value.opt(index), output)
                }
            }
        }
    }

    private fun String.toJsonObjectText(): String {
        val cleaned = trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        if (cleaned.startsWith("{") && cleaned.endsWith("}")) return cleaned

        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return cleaned.substring(start, end + 1)
        }

        throw IllegalStateException("Gemini did not return valid JSON")
    }

    /**
     * Verify if a Gemini API key is valid by making a minimal test call.
     * Returns true if valid, false otherwise.
     */
    suspend fun verifyGeminiKey(apiKey: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val requestBody = JSONObject()
                    .put("model", GEMINI_MODEL)
                    .put("input", "Responde solo: OK")
                postGeminiInteraction(apiKey, requestBody).extractGeminiText().isNotBlank()
            } catch (e: Exception) {
                Log.w(TAG, "Gemini key verification failed: ${e.message}")
                false
            }
        }
    }
}
