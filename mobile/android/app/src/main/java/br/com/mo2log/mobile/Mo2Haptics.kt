package br.com.mo2log.mobile

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View

/** Vibracoes do treino: leve ao concluir uma serie, mais longas no fim do descanso e do treino. */
object Mo2Haptics {
    fun setDone(view: View) {
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY,
        )
    }

    fun restFinished(context: Context) = vibrate(context, longArrayOf(0L, 250L, 150L, 250L))

    fun workoutFinished(context: Context) = vibrate(context, longArrayOf(0L, 120L, 100L, 350L))

    private fun vibrate(context: Context, pattern: LongArray) {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) return
        // Uso de alarme: com a tela apagada, o Android descarta outras vibracoes.
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        try {
            @Suppress("DEPRECATION")
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1), attributes)
        } catch (error: RuntimeException) {
            Log.w("Mo2Haptics", "Vibracao indisponivel", error)
        }
    }
}
