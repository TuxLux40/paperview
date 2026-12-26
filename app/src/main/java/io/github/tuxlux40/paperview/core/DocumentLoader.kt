package io.github.tuxlux40.paperview.core

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

sealed class LoadResult {
    data class Success(val document: LoadedDocument) : LoadResult()
    data class Failure(val title: String, val message: String) : LoadResult()
}

object DocumentLoader {
    // 6 MB soft limit keeps memory usage tiny and UI instantaneous on large log/text dumps.
    private const val MAX_BYTES = 6 * 1024 * 1024

    fun loadFromUri(context: Context, uri: Uri, hintMimeType: String? = null): LoadResult {
        return try {
            val resolver = context.contentResolver
            val (displayName, reportedSize) = queryMetadata(resolver, uri)
            val mimeType = hintMimeType
                ?.takeIf { it.isNotBlank() && it != "*/*" }
                ?: runCatching { resolver.getType(uri) }.getOrNull()

            val stream = resolver.openInputStream(uri)
                ?: return LoadResult.Failure(
                    title = "Datei nicht lesbar",
                    message = "Für diesen Pfad konnte kein Lesestream geöffnet werden."
                )

            val (bytes, truncated) = stream.use { readBounded(it, MAX_BYTES) }
            val (decoded, charsetName) = decodeSmart(bytes)
            val normalizedText = decoded.replace("\r\n", "\n").replace("\r", "\n")
            val resolvedName = displayName
                ?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "Dokument"

            val renderer = FormatDetector.detect(
                fileName = resolvedName,
                mimeType = mimeType,
                sampleContent = normalizedText
            )

            val lineCount = if (normalizedText.isEmpty()) 0 else normalizedText.count { it == '\n' } + 1
            val finalSize = if (reportedSize >= 0L) reportedSize else bytes.size.toLong()

            LoadResult.Success(
                LoadedDocument(
                    uri = uri,
                    fileName = resolvedName,
                    mimeType = mimeType,
                    sizeBytes = finalSize,
                    charsetName = charsetName,
                    rawText = normalizedText,
                    lineCount = lineCount,
                    format = renderer.format,
                    truncated = truncated
                )
            )
        } catch (se: SecurityException) {
            LoadResult.Failure(
                title = "Zugriff verweigert",
                message = "Die Leseberechtigung für diese Datei ist abgelaufen. Bitte öffne sie erneut über den Dateiauswahldialog."
            )
        } catch (e: Exception) {
            LoadResult.Failure(
                title = "Fehler beim Öffnen",
                message = e.localizedMessage ?: "Unbekannter Lesefehler."
            )
        }
    }

    fun loadFromInlineText(text: String, title: String?, mimeType: String?): LoadResult.Success {
        val normalized = text.replace("\r\n", "\n").replace("\r", "\n")
        val renderer = FormatDetector.detect(fileName = title, mimeType = mimeType, sampleContent = normalized)
        val ext = renderer.format.extensions.firstOrNull() ?: "txt"
        val resolvedName = title?.takeIf { it.isNotBlank() } ?: "Geteilter Text.$ext"
        val lineCount = if (normalized.isEmpty()) 0 else normalized.count { it == '\n' } + 1
        return LoadResult.Success(
            LoadedDocument(
                uri = null,
                fileName = resolvedName,
                mimeType = mimeType ?: renderer.format.mimeTypes.firstOrNull(),
                sizeBytes = normalized.toByteArray(Charsets.UTF_8).size.toLong(),
                charsetName = "UTF-8",
                rawText = normalized,
                lineCount = lineCount,
                format = renderer.format,
                isInlineText = true
            )
        )
    }

    private fun queryMetadata(resolver: ContentResolver, uri: Uri): Pair<String?, Long> {
        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            val file = uri.path?.let { java.io.File(it) }
            return file?.name to (file?.length() ?: -1L)
        }
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        val name = if (nameIdx >= 0 && !cursor.isNull(nameIdx)) cursor.getString(nameIdx) else null
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else -1L
                        name to size
                    } else null
                }
        }.getOrNull() ?: (null to -1L)
    }

    private fun readBounded(input: java.io.InputStream, maxBytes: Int): Pair<ByteArray, Boolean> {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        var truncated = false
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            val remaining = maxBytes - total
            if (read > remaining) {
                out.write(buffer, 0, remaining)
                truncated = true
                break
            }
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray() to truncated
    }

    private fun decodeSmart(bytes: ByteArray): Pair<String, String> {
        if (bytes.isEmpty()) return "" to "UTF-8"

        // Check BOM markers first
        when {
            bytes.size >= 3 &&
                bytes[0] == 0xEF.toByte() &&
                bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte() -> {
                return String(bytes, 3, bytes.size - 3, Charsets.UTF_8) to "UTF-8 BOM"
            }
            bytes.size >= 2 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xFE.toByte() -> {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE) to "UTF-16LE"
            }
            bytes.size >= 2 &&
                bytes[0] == 0xFE.toByte() &&
                bytes[1] == 0xFF.toByte() -> {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE) to "UTF-16BE"
            }
        }

        // Strict UTF-8 decoding attempt
        try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            return decoder.decode(ByteBuffer.wrap(bytes)).toString() to "UTF-8"
        } catch (_: Exception) {
            // Fallback to Windows-1252 / ISO-8859-1 for legacy German text files
            val cp1252 = runCatching { Charset.forName("windows-1252") }.getOrDefault(Charsets.ISO_8859_1)
            return String(bytes, cp1252) to cp1252.name().uppercase()
        }
    }
}
