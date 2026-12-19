package org.jellyfin.playback.media3.exoplayer

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.tanh

/**
 * In-process PCM audio processor that applies gain in decibels with soft-knee peak limiting.
 * Used when platform [android.media.audiofx.LoudnessEnhancer] is unavailable or fails on PCM output.
 */
@OptIn(UnstableApi::class)
class VolumeBoostAudioProcessor : BaseAudioProcessor() {
	companion object {
		private const val MIN_ACTIVE_GAIN_DB = 0.01f
		private const val DB_TO_AMPLITUDE_DIVISOR = 20.0
		private const val AMPLITUDE_BASE = 10.0
		private const val LIMITER_THRESHOLD = 0.75f
		private const val LIMITER_HEADROOM = 0.245f
		private const val PCM_16_SCALE = 32768f
		private const val PCM_16_MAX = 32767f
		private const val PCM_16_BYTES_PER_SAMPLE = 2
		private const val PCM_FLOAT_BYTES_PER_SAMPLE = 4
	}

	@Volatile
	var gainDb: Float = 0f

	override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat =
		when (inputAudioFormat.encoding) {
			C.ENCODING_PCM_16BIT,
			C.ENCODING_PCM_FLOAT -> inputAudioFormat

			else -> AudioProcessor.AudioFormat.NOT_SET
		}

	override fun queueInput(inputBuffer: ByteBuffer) {
		val remaining = inputBuffer.remaining()
		if (remaining == 0) return

		val outputBuffer = replaceOutputBuffer(remaining)
		val currentGainDb = gainDb

		if (currentGainDb <= MIN_ACTIVE_GAIN_DB) {
			outputBuffer.put(inputBuffer)
			outputBuffer.flip()
			return
		}

		val linearGain = AMPLITUDE_BASE.pow(currentGainDb.toDouble() / DB_TO_AMPLITUDE_DIVISOR).toFloat()

		when (inputAudioFormat.encoding) {
			C.ENCODING_PCM_16BIT -> processPcm16(inputBuffer, outputBuffer, remaining, linearGain)
			C.ENCODING_PCM_FLOAT -> processPcmFloat(inputBuffer, outputBuffer, remaining, linearGain)
			else -> outputBuffer.put(inputBuffer)
		}

		outputBuffer.flip()
	}

	private fun processPcm16(
		inputBuffer: ByteBuffer,
		outputBuffer: ByteBuffer,
		remainingBytes: Int,
		linearGain: Float,
	) {
		val sampleCount = remainingBytes / PCM_16_BYTES_PER_SAMPLE
		repeat(sampleCount) {
			val normalized = inputBuffer.getShort().toFloat() / PCM_16_SCALE
			val amplified = softLimit(normalized * linearGain)
			val scaled = (amplified * PCM_16_MAX).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
			outputBuffer.putShort(scaled.toShort())
		}
	}

	private fun processPcmFloat(
		inputBuffer: ByteBuffer,
		outputBuffer: ByteBuffer,
		remainingBytes: Int,
		linearGain: Float,
	) {
		val sampleCount = remainingBytes / PCM_FLOAT_BYTES_PER_SAMPLE
		repeat(sampleCount) {
			val amplified = softLimit(inputBuffer.getFloat() * linearGain)
			outputBuffer.putFloat(amplified)
		}
	}

	private fun softLimit(sample: Float): Float {
		val magnitude = abs(sample)
		if (magnitude <= LIMITER_THRESHOLD) return sample

		val excess = (magnitude - LIMITER_THRESHOLD) / LIMITER_HEADROOM
		val limited = LIMITER_THRESHOLD + LIMITER_HEADROOM * tanh(excess.toDouble()).toFloat()
		return sign(sample) * limited
	}
}
