package com.example.ui.feedback

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.data.live.Commentary
import com.example.data.local.BallEntity
import com.example.data.model.ExtraType
import com.example.data.model.InningsState
import com.example.ui.theme.TurfAppPrefs
import java.util.Locale

/**
 * Vibration, tones and voice for the scorer. Everything is best effort: a phone without a
 * vibrator, a muted stream or no TTS engine simply skips that part.
 */
class ScoringFeedback(context: Context) {
    private val app = context.applicationContext
    private val vibrator: Vibrator? = app.getSystemService(Vibrator::class.java)
    private val tones: ToneGenerator? = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }.getOrNull()
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    /** Short, firm buzz for every scoring tap (replaces the barely-felt UI tick). */
    fun tap(prefs: TurfAppPrefs) {
        if (prefs.hapticEnabled) vibrate(longArrayOf(0, 28))
    }

    /** Called once per new ball: big-moment buzz, tone and spoken line. */
    fun onBall(ball: BallEntity, inn: InningsState, prefs: TurfAppPrefs) {
        val kind = kindOf(ball)
        if (prefs.hapticEnabled) when (kind) {
            Kind.SIX, Kind.FOUR -> vibrate(longArrayOf(0, 60, 70, 60))
            Kind.WICKET -> vibrate(longArrayOf(0, 220))
            else -> Unit
        }
        if (prefs.soundEnabled) when (kind) {
            Kind.SIX -> tones?.startTone(ToneGenerator.TONE_CDMA_ALERT_AUTOREDIAL_LITE, 500)
            Kind.FOUR -> tones?.startTone(ToneGenerator.TONE_PROP_ACK, 300)
            Kind.WICKET -> tones?.startTone(ToneGenerator.TONE_SUP_ERROR, 450)
            Kind.EXTRA -> tones?.startTone(ToneGenerator.TONE_PROP_BEEP2, 150)
            Kind.RUNS -> tones?.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
        }
        if (prefs.voiceEnabled) speak(Commentary.speech(ball, inn))
    }

    private fun speak(text: String) {
        val engine = tts
        if (engine == null) {
            tts = TextToSpeech(app) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    tts?.language = Locale.getDefault()
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "turfbox")
                }
            }
        } else if (ttsReady) {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "turfbox")
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate(pattern: LongArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) v.vibrate(VibrationEffect.createWaveform(pattern, -1))
        else v.vibrate(pattern, -1)
    }

    fun release() {
        tones?.release()
        tts?.shutdown()
        tts = null
    }

    private enum class Kind { RUNS, FOUR, SIX, WICKET, EXTRA }

    private fun kindOf(ball: BallEntity): Kind = when {
        ball.isWicket -> Kind.WICKET
        ExtraType.fromCode(ball.extraType) != ExtraType.NONE -> Kind.EXTRA
        ball.runsScored == 6 -> Kind.SIX
        ball.runsScored == 4 -> Kind.FOUR
        else -> Kind.RUNS
    }
}

@Composable
fun rememberScoringFeedback(): ScoringFeedback {
    val context = LocalContext.current
    val feedback = remember { ScoringFeedback(context) }
    DisposableEffect(feedback) { onDispose { feedback.release() } }
    return feedback
}
