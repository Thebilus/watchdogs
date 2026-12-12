package com.dedsec.lab.feature.profiler

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Legal boundary: this never identifies a person. It reads camera EXIF, filename
 * tokens and on-device face landmarks to generate non-biometric username hints.
 */
@Singleton
class FaceHintsService @Inject constructor() {
    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .build()
    )

    suspend fun inspect(context: Context, uri: Uri): FaceHints = withContext(Dispatchers.IO) {
        val filename = queryName(context, uri)
        val exifMap = mutableMapOf<String, String>()
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)?.let { exifMap["DATETIME_ORIGINAL"] = it }
                exif.getAttribute(ExifInterface.TAG_MAKE)?.let { exifMap["CAMERA_MAKE"] = it }
                exif.getAttribute(ExifInterface.TAG_MODEL)?.let { exifMap["CAMERA_MODEL"] = it }
                exif.latLong?.let { exifMap["GPS"] = "%.5f, %.5f".format(it[0], it[1]) }
                exif.getAttribute(ExifInterface.TAG_SOFTWARE)?.let { exifMap["SOFTWARE"] = it }
            }
        }
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull()
        val faces = image?.let { runCatching { detector.process(it).await() }.getOrNull() }
        val candidateBase = filename
            .substringBeforeLast('.')
            .replace(Regex("(?i)^(img|dsc|pxl|dcim|screenshot|photo)[-_]?"), "")
            .replace(Regex("[^A-Za-z0-9._-]"), "")
            .take(40)
        val tokens = mutableSetOf<String>()
        if (candidateBase.isNotBlank() && !candidateBase.all { it.isDigit() }) {
            tokens += candidateBase
            tokens += candidateBase.replace('.', '_')
            tokens += candidateBase.replace(Regex("[._-]"), "")
        }
        val exifYear = exifMap["DATETIME_ORIGINAL"]?.take(4)
        if (exifYear != null) {
            tokens += "user$exifYear"
            tokens += "${exifMap["CAMERA_MAKE"].orEmpty().lowercase().replace(" ", "")}${exifYear}"
        }
        FaceHints(
            source = filename,
            exif = exifMap,
            usernameCandidates = tokens.filter { it.length in 3..32 }.take(8),
            faceCount = faces?.size,
            landmarkCount = faces?.sumOf { it.allLandmarks.size },
            detail = "On-device detection only. No face template or identity match is produced."
        )
    }

    private fun queryName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) return cursor.getString(index)
        }
        return uri.lastPathSegment ?: "image"
    }
}
