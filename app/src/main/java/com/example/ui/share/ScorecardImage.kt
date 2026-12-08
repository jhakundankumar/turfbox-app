package com.example.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import java.io.File
import java.util.Locale

/** Colours for the shared card, taken from the current app theme so the image matches it. */
data class ScorecardImageColors(
    val background: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val outline: Color
)

/**
 * Draws a full scorecard (both innings, batters, bowlers, result) into a PNG and opens the
 * share sheet with the image plus the plain-text summary, ready for WhatsApp.
 */
object ScorecardImage {

    fun share(context: Context, snapshot: MatchSnapshot, colors: ScorecardImageColors, text: String) {
        val file = File(context.cacheDir, "share").apply { mkdirs() }.resolve("turfbox-scorecard.png")
        val bitmap = render(snapshot, colors)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share scorecard"))
    }

    private const val W = 1080f
    private const val PAD = 48f

    fun render(snapshot: MatchSnapshot, colors: ScorecardImageColors): Bitmap {
        val innings = listOfNotNull(snapshot.innings1, snapshot.innings2)
        // Height = header + each innings block (fixed rows) + footer.
        val height = 330f + innings.sumOf { blockHeight(it).toDouble() }.toFloat() + 90f
        val bmp = Bitmap.createBitmap(W.toInt(), height.toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(colors.background.toArgb())

        val title = paint(colors.text, 54f, bold = true)
        val body = paint(colors.text, 32f)
        val bodyBold = paint(colors.text, 32f, bold = true)
        val muted = paint(colors.muted, 28f)
        val accent = paint(colors.accent, 34f, bold = true)

        var y = PAD + 50f
        c.drawText(fit("${snapshot.match.teamAName} vs ${snapshot.match.teamBName}", title, W - 2 * PAD), PAD, y, title)
        y += 46f
        val meta = "${snapshot.match.totalOvers} overs · ${snapshot.match.venue}"
        c.drawText(fit(meta, muted, W - 2 * PAD), PAD, y, muted)
        y += 60f
        val result = snapshot.resultText.ifBlank { if (snapshot.isMatchOver) "Match over" else "In progress" }
        val resultBox = RectF(PAD, y - 44f, W - PAD, y + 26f)
        c.drawRoundRect(resultBox, 22f, 22f, fill(colors.accent.copy(alpha = 0.16f)))
        c.drawText(fit(result, accent, W - 2 * PAD - 40f), PAD + 20f, y + 2f, accent)
        y = 330f - 30f

        innings.forEach { inn ->
            val top = y
            val h = blockHeight(inn) - 30f
            c.drawRoundRect(RectF(PAD, top, W - PAD, top + h), 28f, 28f, fill(colors.card))
            c.drawRoundRect(RectF(PAD, top, W - PAD, top + h), 28f, 28f, stroke(colors.outline))
            var yy = top + 62f
            val left = PAD + 28f
            val right = W - PAD - 28f
            c.drawText(fit(inn.battingTeamName, paint(colors.text, 40f, bold = true), 560f), left, yy, paint(colors.text, 40f, bold = true))
            val score = "${inn.totalRuns}/${inn.wickets}  (${inn.oversFormatted})"
            c.drawText(score, right - paint(colors.text, 40f, bold = true).measureText(score), yy, paint(colors.text, 40f, bold = true))
            yy += 50f
            row(c, left, right, yy, "Batter", "R", "B", "4s", "6s", muted)
            yy += 8f
            inn.batters.filter { it.didBat }.forEach { b ->
                yy += 46f
                val name = if (!b.isOut) "${b.name}*" else b.name
                row(c, left, right, yy, name, "${b.runs}", "${b.ballsFaced}", "${b.fours}", "${b.sixes}", if (!b.isOut) bodyBold else body)
            }
            yy += 56f
            row(c, left, right, yy, "Bowler", "O", "R", "W", "Econ", muted)
            yy += 8f
            inn.bowlers.filter { it.legalBalls > 0 || it.completedOversManual > 0 || it.runsConceded > 0 }.forEach { bw ->
                yy += 46f
                row(c, left, right, yy, bw.name, bw.oversFormatted, "${bw.runsConceded}", "${bw.wickets}", String.format(Locale.US, "%.1f", bw.economyRate), body)
            }
            yy += 50f
            c.drawText("Extras ${inn.extras.total}  ·  4s ${inn.totalFours}  ·  6s ${inn.totalSixes}", left, yy, muted)
            y = top + h + 30f
        }

        c.drawText("Scored with TurfBox", PAD, height - 40f, muted)
        return bmp
    }

    private fun blockHeight(inn: InningsState): Float {
        val batters = inn.batters.count { it.didBat }
        val bowlers = inn.bowlers.count { it.legalBalls > 0 || it.completedOversManual > 0 || it.runsConceded > 0 }
        return 62f + 50f + 8f + batters * 46f + 56f + 8f + bowlers * 46f + 50f + 40f + 30f
    }

    // Name column, then four right-aligned number columns.
    private fun row(c: Canvas, left: Float, right: Float, y: Float, name: String, a: String, b: String, d: String, e: String, p: Paint) {
        val cols = listOf(right - 330f, right - 225f, right - 120f, right)
        c.drawText(fit(name, p, cols[0] - left - 90f), left, y, p)
        listOf(a, b, d, e).forEachIndexed { i, v -> c.drawText(v, cols[i] - p.measureText(v), y, p) }
    }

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
        this.color = color.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
}

@androidx.compose.runtime.Composable
fun scorecardImageColors(): ScorecardImageColors {
    val s = androidx.compose.material3.MaterialTheme.colorScheme
    return ScorecardImageColors(s.background, s.surface, s.onSurface, s.onSurfaceVariant, s.primary, s.outline)
}
