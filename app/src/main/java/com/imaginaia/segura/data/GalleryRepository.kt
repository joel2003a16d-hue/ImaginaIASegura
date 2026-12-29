package com.imaginaia.segura.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class GalleryRepository(private val context: Context) {

    private val galleryDir: File by lazy {
        File(context.filesDir, "gallery").apply { mkdirs() }
    }

    private val indexFile: File by lazy {
        File(galleryDir, "history.json")
    }

    suspend fun saveGeneratedImage(
        bytes: ByteArray,
        prompt: String,
        styleName: String,
        providerName: String,
        modelName: String,
        width: Int,
        height: Int,
        translatedPrompt: String? = null,
        seedUsed: Long? = null,
        qualityName: String? = null
    ): SavedImageRecord = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("No se pudo decodificar la imagen recibida del servidor.")

        val outFile = File(galleryDir, "$id.jpg")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
        }

        val record = SavedImageRecord(
            id = id,
            filePath = outFile.absolutePath,
            prompt = prompt,
            styleName = styleName,
            providerName = providerName,
            modelName = modelName,
            width = bitmap.width.takeIf { it > 0 } ?: width,
            height = bitmap.height.takeIf { it > 0 } ?: height,
            createdAt = System.currentTimeMillis(),
            translatedPrompt = translatedPrompt,
            seedUsed = seedUsed,
            qualityName = qualityName
        )

        val current = loadAllRecordsInternal().toMutableList()
        current.add(0, record)
        persistRecords(current)
        record
    }

    suspend fun loadRecords(): List<SavedImageRecord> = withContext(Dispatchers.IO) {
        loadAllRecordsInternal()
    }

    suspend fun deleteRecord(id: String): List<SavedImageRecord> = withContext(Dispatchers.IO) {
        val current = loadAllRecordsInternal().toMutableList()
        val removed = current.firstOrNull { it.id == id }
        if (removed != null) {
            File(removed.filePath).delete()
            current.remove(removed)
            persistRecords(current)
        }
        current
    }

    suspend fun clearAll(): List<SavedImageRecord> = withContext(Dispatchers.IO) {
        val current = loadAllRecordsInternal()
        current.forEach { File(it.filePath).delete() }
        persistRecords(emptyList())
        emptyList()
    }

    suspend fun exportToDeviceGallery(record: SavedImageRecord): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val srcFile = File(record.filePath)
                if (!srcFile.exists()) {
                    throw IllegalStateException("El archivo de la imagen no está disponible.")
                }
                val fileName = "ImaginaIA_${record.createdAt}.jpg"
                val resolver = context.contentResolver

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/ImaginaIA Segura"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("No se pudo crear el archivo en la galería.")
                    resolver.openOutputStream(uri)?.use { output ->
                        srcFile.inputStream().use { input -> input.copyTo(output) }
                    } ?: throw IllegalStateException("No se pudo escribir en la galería.")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } else {
                    @Suppress("DEPRECATION")
                    val picturesDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "ImaginaIA Segura"
                    ).apply { mkdirs() }
                    val target = File(picturesDir, fileName)
                    srcFile.copyTo(target, overwrite = true)
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DATA, target.absolutePath)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    }
                    resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                }
                "Guardada en Imágenes/ImaginaIA Segura"
            }
        }

    fun createShareIntent(record: SavedImageRecord): Intent {
        val file = File(record.filePath)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Creada con ImaginaIA Segura: \"${record.prompt}\"")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun loadAllRecordsInternal(): List<SavedImageRecord> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(indexFile.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val path = obj.getString("filePath")
                    if (File(path).exists()) {
                        val seedVal = if (obj.has("seedUsed") && !obj.isNull("seedUsed")) {
                            obj.optLong("seedUsed")
                        } else null
                        add(
                            SavedImageRecord(
                                id = obj.getString("id"),
                                filePath = path,
                                prompt = obj.getString("prompt"),
                                styleName = obj.optString("styleName", "Fotorrealista"),
                                providerName = obj.optString("providerName", "AI Horde"),
                                modelName = obj.optString("modelName", ""),
                                width = obj.optInt("width", 512),
                                height = obj.optInt("height", 512),
                                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                                translatedPrompt = obj.optString("translatedPrompt").takeIf { it.isNotBlank() },
                                seedUsed = seedVal,
                                qualityName = obj.optString("qualityName").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistRecords(records: List<SavedImageRecord>) {
        val array = JSONArray()
        records.forEach { rec ->
            array.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("filePath", rec.filePath)
                    put("prompt", rec.prompt)
                    put("styleName", rec.styleName)
                    put("providerName", rec.providerName)
                    put("modelName", rec.modelName)
                    put("width", rec.width)
                    put("height", rec.height)
                    put("createdAt", rec.createdAt)
                    if (!rec.translatedPrompt.isNullOrBlank()) {
                        put("translatedPrompt", rec.translatedPrompt)
                    }
                    if (rec.seedUsed != null) {
                        put("seedUsed", rec.seedUsed)
                    }
                    if (!rec.qualityName.isNullOrBlank()) {
                        put("qualityName", rec.qualityName)
                    }
                }
            )
        }
        indexFile.writeText(array.toString())
    }
}
