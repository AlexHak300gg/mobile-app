package org.example.domain.sound

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Короткие сигналы при съёмке: щелчок затвора и старт записи видео.
 * Воспроизведение управляется переключателем «Звук» в настройках.
 */
class ShutterSoundPlayer(context: Context) {

    private var toneGenerator: ToneGenerator? = null

    /** Сигнал фотографирования. */
    fun playShutter() = play(ToneGenerator.TONE_PROP_BEEP, 150)

    /** Сигнал начала записи видео. */
    fun playRecordStart() = play(ToneGenerator.TONE_PROP_ACK, 200)

    /** Освобождает ресурсы плеера. */
    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }

    private fun play(tone: Int, durationMs: Int) {
        runCatching { tone()?.startTone(tone, durationMs) }
    }

    // ToneGenerator может отсутствовать/падать на части устройств — тогда звук просто не играет.
    private fun tone(): ToneGenerator? = toneGenerator ?: runCatching {
        ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80).also { toneGenerator = it }
    }.getOrNull()
}
