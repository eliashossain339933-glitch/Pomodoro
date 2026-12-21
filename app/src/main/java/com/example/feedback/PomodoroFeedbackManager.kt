package com.example.feedback

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.TimerPhase
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PomodoroFeedbackManager(private val context: Context) {

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun performTapHaptic(enabled: Boolean) {
        if (!enabled) return
        vibrate(durationMs = 18L, amplitude = 90)
    }

    fun performCompletionHaptic(enabled: Boolean) {
        if (!enabled) return
        val vibrator = getVibrator() ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0L, 90L, 80L, 140L)
            val amplitudes = intArrayOf(0, 160, 0, 210)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0L, 90L, 80L, 140L), -1)
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        val vibrator = getVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }

    private fun getVibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    /**
     * Synthesizes a warm ceramic/bell triad chime (F4 -> C5 -> F5 harmonics)
     * with soft exponential decay so no external audio file is required.
     */
    suspend fun playCompletionChime(enabled: Boolean, isFocusComplete: Boolean) {
        if (!enabled) return
        withContext(Dispatchers.Default) {
            try {
                val sampleRate = 44100
                val durationSeconds = 1.65
                val numSamples = (sampleRate * durationSeconds).toInt()
                val pcm = ShortArray(numSamples)

                val baseFreq = if (isFocusComplete) 523.25 else 440.0 // C5 for focus done, A4 for break done
                val secondFreq = if (isFocusComplete) 659.25 else 554.37 // E5 / C#5
                val thirdFreq = if (isFocusComplete) 783.99 else 659.25 // G5 / E5

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val n1 = bellVoice(t, start = 0.0, freq = baseFreq, decay = 2.6, gain = 0.36)
                    val n2 = bellVoice(t, start = 0.18, freq = secondFreq, decay = 2.4, gain = 0.28)
                    val n3 = bellVoice(t, start = 0.36, freq = thirdFreq, decay = 2.0, gain = 0.24)
                    val sample = (n1 + n2 + n3).coerceIn(-0.95, 0.95)
                    pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                }

                val bufferSize = pcm.size * 2
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(pcm, 0, pcm.size)
                audioTrack.play()
                Thread.sleep((durationSeconds * 1000).toLong() + 100L)
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Exception) {
                // Gracefully ignore audio errors on headless or muted devices
            }
        }
    }

    private fun bellVoice(t: Double, start: Double, freq: Double, decay: Double, gain: Double): Double {
        if (t < start) return 0.0
        val localT = t - start
        val attack = (localT / 0.015).coerceAtMost(1.0)
        val envelope = attack * exp(-decay * localT)
        val fundamental = sin(2.0 * PI * freq * localT)
        val overtone = 0.25 * sin(2.0 * PI * (freq * 2.0) * localT) * exp(-1.5 * localT)
        return (fundamental + overtone) * envelope * gain
    }

    fun showCompletionNotification(enabled: Boolean, completedPhase: TimerPhase, label: String) {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (completedPhase == TimerPhase.FOCUS) {
            context.getString(R.string.notification_focus_done_title)
        } else {
            context.getString(R.string.notification_break_done_title)
        }
        val displayLabel = label.ifBlank { context.getString(R.string.intention_default_label) }
        val body = if (completedPhase == TimerPhase.FOCUS) {
            context.getString(R.string.notification_focus_done_body, displayLabel)
        } else {
            context.getString(R.string.notification_break_done_body)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "pomodoro_session_alerts"
        private const val NOTIFICATION_ID = 4201
    }
}
