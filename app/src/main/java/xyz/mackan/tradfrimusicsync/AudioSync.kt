package xyz.mackan.tradfrimusicsync

import android.content.Context
import android.util.Log
import be.tarsos.dsp.AudioDispatcher
import be.tarsos.dsp.AudioEvent
import be.tarsos.dsp.AudioProcessor
import be.tarsos.dsp.onsets.ComplexOnsetDetector
import be.tarsos.dsp.onsets.OnsetHandler
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

object AudioSync {

    fun startAudioAnalysis(context: Context, onBeat: (Float) -> Unit) {
        val sampleRate = 44100
        val bufferSize = 2048
        val overlap = 1024

        val dispatcher = createDispatcherFromMic(context, sampleRate, bufferSize, overlap)
        if (dispatcher == null) {
            Log.w("AudioSync", "Dispatcher not created (no permission or audio init error).")
            return
        }

        // --- Complex onset detector setup ---
        val fftSize = bufferSize
        val peakThreshold = 8.0
        val minInterval = 0.1         // seconds between onsets
        val silenceThreshold = 0.01   // minimum amplitude

        val onsetDetector = ComplexOnsetDetector(
            fftSize,
            peakThreshold,
            minInterval,
            silenceThreshold
        )

        val onsetHandler = object : OnsetHandler {
            override fun handleOnset(time: Double, salience: Double) {
                // Call onBeat with normalized salience
                onBeat(min(salience.toFloat(), 1f))
                Log.d("AudioSync", "Onset detected at $time s with salience $salience")
            }
        }

        onsetDetector.setHandler(onsetHandler)
        dispatcher.addAudioProcessor(onsetDetector)

        // --- RMS (volume spike) fallback ---
        dispatcher.addAudioProcessor(object : AudioProcessor {
            private var lastRms = 0f

            override fun process(event: AudioEvent): Boolean {
                val buffer = event.floatBuffer
                var sum = 0f
                for (sample in buffer) sum += sample * sample
                val rms = sqrt(sum / buffer.size)
                val delta = abs(rms - lastRms)
                lastRms = rms

                if (delta > 0.02f) {
                    onBeat(min(delta * 10f, 1f))
                }
                return true
            }

            override fun processingFinished() {}
        })

        // --- Run dispatcher in background ---
        thread(start = true, name = "AudioSyncThread") {
            try {
                dispatcher.run()
            } catch (e: Exception) {
                Log.e("AudioSync", "Error running audio dispatcher", e)
            }
        }

        Log.i("AudioSync", "🎧 Audio analysis started.")
    }
}
