package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class FeedbackController(private val context: Context) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  fun playSuccessFeedback() {
    scope.launch {
      vibrateLightSuccess()
      playSynthesizedChime()
    }
  }

  fun playDuplicateErrorFeedback() {
    scope.launch {
      vibrateStrongError()
      playSynthesizedAlarmBuzz()
    }
  }

  @Suppress("DEPRECATION")
  private fun getVibrator(): Vibrator? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      manager?.defaultVibrator
    } else {
      context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
  }

  @Suppress("DEPRECATION")
  private fun vibrateLightSuccess() {
    try {
      val vibrator = getVibrator() ?: return
      if (!vibrator.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE))
      } else {
        vibrator.vibrate(70L)
      }
    } catch (_: Exception) {
    }
  }

  @Suppress("DEPRECATION")
  private fun vibrateStrongError() {
    try {
      val vibrator = getVibrator() ?: return
      if (!vibrator.hasVibrator()) return
      val pattern = longArrayOf(0L, 220L, 90L, 260L, 90L, 280L)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255)
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
      } else {
        vibrator.vibrate(pattern, -1)
      }
    } catch (_: Exception) {
    }
  }

  private fun playSynthesizedChime() {
    val played =
      playToneSequence(
        notes = listOf(880.0 to 90, 1318.5 to 140),
        squareWave = false,
      )
    if (!played) {
      fallbackTone(ToneGenerator.TONE_PROP_ACK, 180)
    }
  }

  private fun playSynthesizedAlarmBuzz() {
    val played =
      playToneSequence(
        notes = listOf(310.0 to 160, 0.0 to 60, 240.0 to 240, 0.0 to 60, 220.0 to 260),
        squareWave = true,
      )
    if (!played) {
      fallbackTone(ToneGenerator.TONE_SUP_ERROR, 400)
    }
  }

  private fun playToneSequence(notes: List<Pair<Double, Int>>, squareWave: Boolean): Boolean {
    return try {
      val sampleRate = 22050
      val totalSamples = notes.sumOf { (_, ms) -> (sampleRate * ms) / 1000 }
      val buffer = ShortArray(totalSamples)
      var index = 0

      for ((freq, ms) in notes) {
        val count = (sampleRate * ms) / 1000
        for (i in 0 until count) {
          if (freq <= 0.0) {
            buffer[index++] = 0
          } else {
            val angle = 2.0 * PI * i * freq / sampleRate
            val raw = sin(angle)
            val wave = if (squareWave) if (raw >= 0) 0.75 else -0.75 else raw * 0.65
            // Gentle fade-out at end of each note to avoid clicks
            val envelope =
              if (i > count - 150) ((count - i).toDouble() / 150.0).coerceIn(0.0, 1.0) else 1.0
            buffer[index++] = (wave * envelope * Short.MAX_VALUE).toInt().toShort()
          }
        }
      }

      val audioTrack =
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(
                if (squareWave) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION
              )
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
          .setBufferSizeInBytes(buffer.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

      audioTrack.write(buffer, 0, buffer.size)
      audioTrack.play()
      Thread.sleep(notes.sumOf { it.second.toLong() } + 80L)
      audioTrack.stop()
      audioTrack.release()
      true
    } catch (_: Exception) {
      false
    }
  }

  private fun fallbackTone(toneType: Int, durationMs: Int) {
    try {
      val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 95)
      toneGen.startTone(toneType, durationMs)
      Thread.sleep(durationMs.toLong() + 50L)
      toneGen.release()
    } catch (_: Exception) {
    }
  }
}
