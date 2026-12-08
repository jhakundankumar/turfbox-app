package com.example.ui.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.data.model.PlayerCareerStats
import java.io.File
import java.util.Locale

/** A 1080x1350 (Instagram/WhatsApp-status friendly) card of a player's career numbers, photo and badges. */
object PlayerCardImage {
    private const val W = 1080
    private const val H = 1350
    private const val PAD = 60f

    fun render(stats: PlayerCareerStats, photo: File?, awards: List<String>, colors: ScorecardImageColors): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(colors.background.toArgb())

        // Header band
        c.drawRoundRect(RectF(PAD - 20f, PAD - 20f, W - PAD + 20f, 470f), 48f, 48f, fill(colors.accent))
        val onAccent = if (luminance(colors.accent) > 0.5f) Color(0xFF0C1410) else Color.White
        c.drawText("TURFBOX · PLAYER CARD", PAD + 20f, PAD + 40f, paint(onAccent.copy(alpha = 0.75f), 30f, bold = true))

        // Photo (circle) or initials
        val cx = PAD + 150f; val cy = 270f; val r = 130f
        val photoBmp = photo?.takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
        if (photoBmp != null) {
            val shader = BitmapShader(photoBmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val scale = (2 * r) / minOf(photoBmp.width, photoBmp.height)
            shader.setLocalMatrix(Matrix().apply {
                postScale(scale, scale)
                postTranslate(cx - photoBmp.width * scale / 2, cy - photoBmp.height * scale / 2)
            })
            c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
            photoBmp.recycle()
        } else {
            c.drawCircle(cx, cy, r, fill(onAccent))
            val initials = stats.profile.name.trim().split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercase() }.ifBlank { "P" }
            val p = paint(colors.accent, 100f, bold = true)
            c.drawText(initials, cx - p.measureText(initials) / 2, cy + 36f, p)
        }
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 8f; color = onAccent.toArgb() })

        val textLeft = cx + r + 40f
        val maxText = W - PAD - 20f - textLeft
        val nameP = paint(onAccent, 64f, bold = true)
        c.drawText(fit(stats.profile.name, nameP, maxText), textLeft, 250f, nameP)
        val role = listOfNotNull(stats.primaryTeamName.takeIf { it.isNotBlank() }, stats.profile.bowlingStyle.takeIf { it != "None / Batter" })
            .joinToString(" · ").ifBlank { "Batter" }
        c.drawText(fit(role, paint(onAccent.copy(alpha = 0.8f), 34f), maxText), textLeft, 305f, paint(onAccent.copy(alpha = 0.8f), 34f))
        c.drawText("${stats.matchesPlayed} matches", textLeft, 360f, paint(onAccent, 34f, bold = true))

        // Stat grid: 3 columns x 3 rows
        val cells = listOf(
            "${stats.totalRuns}" to "Runs",
            "${stats.highestScore}" to "Best",
            String.format(Locale.US, "%.1f", stats.strikeRate) to "Strike rate",
            "${stats.totalFours}" to "Fours",
            "${stats.totalSixes}" to "Sixes",
            String.format(Locale.US, "%.1f", stats.battingAverage) to "Average",
            "${stats.totalWickets}" to "Wickets",
            String.format(Locale.US, "%.1f", stats.economyRate) to "Economy",
            "${stats.catches}" to "Catches"
        )
        val gridTop = 520f; val cellW = (W - 2 * PAD) / 3; val cellH = 170f
        cells.forEachIndexed { i, (v, label) ->
            val col = i % 3; val rowI = i / 3
            val l = PAD + col * cellW; val t = gridTop + rowI * (cellH + 16f)
            val box = RectF(l + 8f, t, l + cellW - 8f, t + cellH)
            c.drawRoundRect(box, 28f, 28f, fill(colors.card))
            c.drawRoundRect(box, 28f, 28f, stroke(colors.outline))
            val vp = paint(colors.text, 62f, bold = true)
            c.drawText(v, box.centerX() - vp.measureText(v) / 2, t + 88f, vp)
            val lp = paint(colors.muted, 28f)
            c.drawText(label, box.centerX() - lp.measureText(label) / 2, t + 136f, lp)
        }

        // Recent form: last innings as bars
        var y = gridTop + 3 * (cellH + 16f) + 40f
        c.drawText("RECENT FORM", PAD, y, paint(colors.muted, 28f, bold = true))
        val form = stats.recentInnings.takeLast(6)
        if (form.isEmpty()) {
            c.drawText("No innings yet", PAD, y + 60f, paint(colors.muted, 30f))
        } else {
            val maxRuns = (form.maxOf { it.first }).coerceAtLeast(10)
            val barW = 110f; val barMaxH = 110f; val baseY = y + 160f
            form.forEachIndexed { i, (runs, notOut) ->
                val l = PAD + i * (barW + 40f)
                val h = (runs.toFloat() / maxRuns * barMaxH).coerceAtLeast(6f)
                c.drawRoundRect(RectF(l, baseY - h, l + barW, baseY), 14f, 14f, fill(colors.accent))
                val label = if (notOut) "$runs*" else "$runs"
                val lp = paint(colors.text, 30f, bold = true)
                c.drawText(label, l + barW / 2 - lp.measureText(label) / 2, baseY - h - 12f, lp)
            }
        }

        // Badges
        y += 230f
        if (awards.isNotEmpty()) {
            val bp = paint(colors.text, 30f, bold = true)
            var x = PAD
            awards.take(4).forEach { a ->
                val w = bp.measureText(a) + 44f
                if (x + w > W - PAD) return@forEach
                c.drawRoundRect(RectF(x, y - 42f, x + w, y + 16f), 30f, 30f, stroke(colors.accent))
                c.drawText(a, x + 22f, y, bp)
                x += w + 14f
            }
        }

        c.drawText("Scored with TurfBox", PAD, H - 40f, paint(colors.muted, 28f))
        return bmp
    }

    fun share(context: Context, bitmap: Bitmap, name: String) {
        val file = File(context.cacheDir, "share").apply { mkdirs() }.resolve("turfbox-player.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$name's TurfBox player card")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share player card"))
    }

    /**
     * Saves into the phone's Pictures/TurfBox album. Android 10+ needs no permission for this.
     * ponytail: older phones (Android 7-9) get false and use Share instead; add WRITE_EXTERNAL_STORAGE if that matters.
     */
    fun saveToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/TurfBox")
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return false
            true
        }.getOrDefault(false)
    }

    private fun luminance(c: Color) = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue

    private fun fit(text: String, p: Paint, maxWidth: Float): String {
        if (p.measureText(text) <= maxWidth) return text
        var t = text
        while (t.length > 1 && p.measureText("$t…") > maxWidth) t = t.dropLast(1)
        return "$t…"
    }

    private fun paint(color: Color, size: Float, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun fill(color: Color) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toArgb() }

    private fun stroke(color: Color) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb(); style = Paint.Style.STROKE; strokeWidth = 4f
    }
}
