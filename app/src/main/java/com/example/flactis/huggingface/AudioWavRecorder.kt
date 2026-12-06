package com.example.flactis.huggingface

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

class AudioWavRecorder {

    @SuppressLint("MissingPermission")
    suspend fun recordUtteranceWav(
        maxDurationMs: Long = 7000L,
        silenceTimeoutMs: Long = 1400L,
        onRmsLevel: (Float) -> Unit,
        shouldStop: () -> Boolean
    ): ByteArray? = withContext(Dispatchers.IO) {
        val sampleRate = 16000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding).coerceAtLeast(4096)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                channelConfig,
                encoding,
                minBuf * 2
            )
        }.getOrNull() ?: return@withContext null

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@withContext null
        }

        val pcmOut = ByteArrayOutputStream()
        val shortBuf = ShortArray(minBuf / 2)
        val startMs = System.currentTimeMillis()
        var lastSpeechMs = startMs
        var heardSpeech = false

        try {
            recorder.startRecording()
            while (isActive && !shouldStop()) {
                val elapsed = System.currentTimeMillis() - startMs
                if (elapsed >= maxDurationMs) break

                val readCount = recorder.read(shortBuf, 0, shortBuf.size)
                if (readCount > 0) {
                    var sumSq = 0.0
                    val byteBuf = ByteBuffer.allocate(readCount * 2).order(ByteOrder.LITTLE_ENDIAN)
                    for (i in 0 until readCount) {
                        val s = shortBuf[i]
                        sumSq += s.toDouble() * s.toDouble()
                        byteBuf.putShort(s)
                    }
                    pcmOut.write(byteBuf.array())

                    val rms = sqrt(sumSq / readCount).toFloat()
                    val norm = (rms / 6000f).coerceIn(0f, 1f)
                    onRmsLevel(norm)

                    if (rms > 650f) {
                        heardSpeech = true
                        lastSpeechMs = System.currentTimeMillis()
                    } else if (heardSpeech && (System.currentTimeMillis() - lastSpeechMs) >= silenceTimeoutMs) {
                        break
                    }
                }
            }
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
            onRmsLevel(0f)
        }

        val pcmBytes = pcmOut.toByteArray()
        if (pcmBytes.size < 3200) return@withContext null
        wrapWithWavHeader(pcmBytes, sampleRate, 1, 16)
    }

    private fun wrapWithWavHeader(pcm: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val totalDataLen = pcm.size + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcm.size)
        }.array()
        return header + pcm
    }
}
