package com.example.ui.photos

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.ui.theme.AlertDialog
import com.example.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale

/**
 * Small on-device photo store. Every photo is shrunk and saved as JPEG:
 * player avatars at most 320 px (~20 KB), ceremony photos at most 1280 px (~150 KB).
 * Player photos are keyed by name, like career stats, so no database change is needed.
 */
object PhotoStore {
    const val AVATAR_PX = 320
    const val CEREMONY_PX = 1280

    /** Bumped after every save/delete so composables reading photos refresh. */
    var version by mutableIntStateOf(0)
        private set
    private val cache = HashMap<String, ImageBitmap?>()

    /** Lets the sync send a new photo at once. */
    @Volatile
    var onChange: (() -> Unit)? = null

    fun playerFile(context: Context, name: String) =
        File(File(context.filesDir, "photos/players").apply { mkdirs() }, key(name) + ".jpg")

    fun awardFile(context: Context, matchId: Long, award: String) =
        File(File(context.filesDir, "photos/awards").apply { mkdirs() }, "m${matchId}_$award.jpg")

    private fun key(name: String) =
        name.trim().lowercase(Locale.ROOT).let { n ->
            // Names in other scripts would all become "_", so they get a number of their own
            n.replace(Regex("[^a-z0-9]+"), "_").ifBlank { "player" } + if (n.any { it.code > 127 }) "_" + Integer.toHexString(n.hashCode()) else ""
        }

    /** Shrinks [uri] to [maxPx] on the long side, fixes camera rotation, saves as JPEG. Blocking: call off the main thread. */
    fun save(context: Context, uri: Uri, target: File, maxPx: Int, quality: Int = 80): Boolean = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching false
        val rotation = resolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val scale = minOf(1f, maxPx.toFloat() / maxOf(decoded.width, decoded.height))
        val matrix = Matrix().apply { postScale(scale, scale); postRotate(rotation) }
        val out = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        target.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, quality, it) }
        invalidate()
        true
    }.getOrDefault(false)

    /** A photo from a connected phone. */
    fun write(file: File, bytes: ByteArray) {
        file.writeBytes(bytes)
        invalidate()
    }

    fun delete(file: File) {
        file.delete()
        invalidate()
    }

    /** Keeps a player's photo when their profile is renamed. */
    fun renamePlayer(context: Context, oldName: String, newName: String) {
        if (key(oldName) == key(newName)) return
        val from = playerFile(context, oldName)
        if (from.exists()) from.renameTo(playerFile(context, newName))
        invalidate()
    }

    fun load(file: File): ImageBitmap? = synchronized(cache) {
        cache.getOrPut(file.path) {
            if (file.exists()) BitmapFactory.decodeFile(file.path)?.asImageBitmap() else null
        }
    }

    private fun invalidate() {
        synchronized(cache) { cache.clear() }
        version++
        onChange?.invoke()
    }
}

/** The player's saved photo, or null. Recomposes when photos change. */
@Composable
fun playerPhoto(name: String): ImageBitmap? {
    val context = LocalContext.current
    val v = PhotoStore.version
    return remember(name, v) { if (name.isBlank()) null else PhotoStore.load(PhotoStore.playerFile(context, name)) }
}

/**
 * Returns a function that asks "Camera or Gallery?" and then hands the chosen image to [onPicked].
 * Camera shots go to a temp file in cache/share (the FileProvider path) and are deleted by the OS cache cleanup.
 */
@Composable
fun rememberPhotoPicker(onPicked: (Uri) -> Unit): () -> Unit {
    val context = LocalContext.current
    var showChooser by remember { mutableStateOf(false) }
    val tempUri = remember {
        val f = File(File(context.cacheDir, "share").apply { mkdirs() }, "camera.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) onPicked(tempUri) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) camera.launch(tempUri)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let(onPicked) }

    if (showChooser) {
        AlertDialog(
            onDismissRequest = { showChooser = false },
            title = { Text("Add photo") },
            text = { Text("Take a new photo or pick one from your gallery. It's saved small to keep the app light.") },
            confirmButton = {
                TextButton(onClick = {
                    showChooser = false
                    // The app declares CAMERA (for QR scanning), so Android requires it granted before using the camera app.
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        camera.launch(tempUri)
                    } else {
                        permission.launch(Manifest.permission.CAMERA)
                    }
                }) { Text("Camera") }
            },
            dismissButton = {
                TextButton(onClick = { showChooser = false; gallery.launch("image/*") }) { Text("Gallery") }
            }
        )
    }
    return { showChooser = true }
}
