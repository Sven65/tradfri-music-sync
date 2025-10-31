package xyz.mackan.tradfrimusicsync

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.content.ContextCompat
import be.tarsos.dsp.AudioDispatcher
import be.tarsos.dsp.io.TarsosDSPAudioFormat
import be.tarsos.dsp.io.TarsosDSPAudioInputStream

class AndroidAudioInputStream(
    private val record: AudioRecord,
    private val format: TarsosDSPAudioFormat
) : TarsosDSPAudioInputStream {
    override fun read(b: ByteArray, off: Int, len: Int): Int = record.read(b, off, len)
    override fun getFormat(): TarsosDSPAudioFormat = format
    override fun getFrameLength(): Long = -1
    override fun skip(bytesToSkip: Long): Long = 0
    override fun close() {
        record.stop()
        record.release()
    }
}

fun createDispatcherFromMic(
    context: Context,
    sampleRate: Int,
    audioBufferSize: Int,
    bufferOverlap: Int
): AudioDispatcher? {
    // ✅ Explicitly check permission before touching AudioRecord
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
        != PackageManager.PERMISSION_GRANTED
    ) {
        Log.w("Audio", "Microphone permission not granted, skipping audio dispatcher creation.")
        return null
    }

    val minBuffer = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    )

    val record = AudioRecord(
        MediaRecorder.AudioSource.MIC,
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
        minBuffer
    )

    record.startRecording()

    val format = TarsosDSPAudioFormat(sampleRate.toFloat(), 16, 1, true, false)
    val stream = AndroidAudioInputStream(record, format)
    return AudioDispatcher(stream, audioBufferSize, bufferOverlap)
}
