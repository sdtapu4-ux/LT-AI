package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

data class ExtractedFileResult(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val extractedText: String,
    val pageCount: Int = 1
)

object DocumentAndMediaHelper {
    const val MAX_UPLOAD_BYTES = 20L * 1024L * 1024L

    fun getFileMetadata(context: Context, uri: Uri): Triple<String, String, Long> {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        var name = "document"
        var size = 0L
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
        return Triple(name, mime, size)
    }

    suspend fun extractDocument(context: Context, uri: Uri): Result<ExtractedFileResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (name, mime, size) = getFileMetadata(context, uri)
                if (size > MAX_UPLOAD_BYTES) {
                    error("File exceeds 20 MB limit ($name).")
                }
                val lower = name.lowercase()
                val textAndPages = when {
                    mime.contains("pdf") || lower.endsWith(".pdf") -> extractPdfTextAndCount(context, uri)
                    lower.endsWith(".docx") -> extractDocxText(context, uri) to 1
                    mime.startsWith("text/") ||
                        lower.endsWith(".txt") ||
                        lower.endsWith(".md") ||
                        lower.endsWith(".kt") ||
                        lower.endsWith(".py") ||
                        lower.endsWith(".json") ||
                        lower.endsWith(".csv") -> {
                        val raw = context.contentResolver.openInputStream(uri)?.use {
                            it.readBytes().toString(Charset.forName("UTF-8"))
                        }.orEmpty()
                        raw.take(120_000) to 1
                    }
                    else -> error("Unsupported file format: $name")
                }
                ExtractedFileResult(
                    fileName = name,
                    mimeType = mime,
                    sizeBytes = size,
                    extractedText = textAndPages.first.ifBlank {
                        "No selectable text layer detected in $name. Upload to LT AI backend for OCR/RAG indexing."
                    },
                    pageCount = textAndPages.second
                )
            }
        }

    private fun extractPdfTextAndCount(context: Context, uri: Uri): Pair<String, Int> {
        var pageCount = 1
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            runCatching {
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount.coerceAtLeast(1)
                }
            }
        }
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
        // Extract readable ASCII/UTF-8 text strings inside PDF text operators (Tj / TJ) as lightweight local preview
        val content = rawBytes.toString(Charsets.ISO_8859_1)
        val regex = Regex("\\(([^()]{2,240})\\)\\s*Tj")
        val matches = regex.findAll(content).map { it.groupValues[1] }
            .filter { s -> s.any { it.isLetterOrDigit() } }
            .take(500)
            .joinToString(" ")
        val cleaned = matches.replace("\\n", "\n").replace("\\(", "(").replace("\\)", ")").trim()
        return cleaned to pageCount
    }

    private fun extractDocxText(context: Context, uri: Uri): String {
        val sb = StringBuilder()
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val xml = zip.readBytes().toString(Charsets.UTF_8)
                        val stripped = xml.replace(Regex("<[^>]+>"), " ")
                            .replace(Regex("\\s+"), " ")
                            .trim()
                        sb.append(stripped)
                        break
                    }
                    entry = zip.nextEntry
                }
            }
        }
        return sb.toString().take(120_000)
    }

    suspend fun compressImageToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1280,
        quality: Int = 82
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimension || bounds.outHeight / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: error("Unable to decode image.")
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bitmap.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }
    }
}
