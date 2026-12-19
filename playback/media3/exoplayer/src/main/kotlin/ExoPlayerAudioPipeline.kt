package org.jellyfin.playback.media3.exoplayer

import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import timber.log.Timber
import kotlin.math.roundToInt

/**
 * Manages audio gain applied to decoded PCM playback.
 *
 * - User volume amplification (0..+20 dB) is applied by the in-process [VolumeBoostAudioProcessor]
 *   attached to the Media3 audio sink, so it behaves consistently on stereo and multichannel PCM
 *   (including decoded Dolby Digital 5.1) without depending on vendor audio effects.
 * - Jellyfin's per-item normalization gain continues to use Android [LoudnessEnhancer].
 * - Compressed passthrough and offloaded audio bypass PCM processing entirely; callers force PCM
 *   decoding (software decode with PCM-only audio capabilities) whenever volume boost is active.
 */
@OptIn(UnstableApi::class)
class ExoPlayerAudioPipeline @JvmOverloads constructor(
	private val loudnessEnhancerFactory: (Int) -> LoudnessEnhancer? = { sessionId -> LoudnessEnhancer(sessionId) },
) {
	companion object {
		const val MIN_VOLUME_BOOST_DB = 0f
		const val MAX_VOLUME_BOOST_DB = 20f
		private const val ACTIVE_GAIN_EPSILON_DB = 0.01f
		private const val MILLIBELS_PER_DB = 100f
	}

	private var loudnessEnhancer: LoudnessEnhancer? = null
	private val volumeBoostProcessor = VolumeBoostAudioProcessor()

	/**
	 * Media3 [AudioProcessor] instance to attach to the audio sink (DefaultAudioSink).
	 */
	val audioProcessor: AudioProcessor
		get() = volumeBoostProcessor

	var normalizationGain: Float? = null
		set(value) {
			Timber.d("Normalization gain changed to $value")
			field = value
			applyNormalizationGain()
		}

	var volumeBoostDb: Float = 0f
		set(value) {
			val clamped = value.coerceIn(MIN_VOLUME_BOOST_DB, MAX_VOLUME_BOOST_DB)
			Timber.d("Volume boost changed to $clamped dB")
			field = clamped
			applyVolumeBoost()
		}

	var lastAudioEncoding: Int = C.ENCODING_INVALID
		private set

	var isOffloadActive: Boolean = false
		private set

	var isPcmOutput: Boolean = true
		private set

	/**
	 * Whether [LoudnessEnhancer] is currently active for Jellyfin's normalization gain.
	 */
	var isLoudnessEnhancerActive: Boolean = false
		private set

	fun isPassthroughOrOffloadActive(): Boolean =
		lastAudioEncoding != C.ENCODING_INVALID && !isPcmOutput

	fun onAudioTrackInitialized(encoding: Int, offload: Boolean) {
		lastAudioEncoding = encoding
		isOffloadActive = offload
		isPcmOutput = Util.isEncodingLinearPcm(encoding) && !offload
		Timber.d("AudioTrack initialized: encoding=$encoding offload=$offload isPcmOutput=$isPcmOutput")
		applyNormalizationGain()
		applyVolumeBoost()
	}

	fun setAudioSessionId(audioSessionId: Int) {
		Timber.d("Audio session id changed to $audioSessionId")

		loudnessEnhancer?.release()
		loudnessEnhancer = if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) {
			null
		} else {
			runCatching { loudnessEnhancerFactory(audioSessionId) }
				.onFailure { Timber.w(it, "Failed to create LoudnessEnhancer for session $audioSessionId") }
				.getOrNull()
		}

		applyNormalizationGain()
	}

	fun release() {
		runCatching { loudnessEnhancer?.release() }
		loudnessEnhancer = null
		isLoudnessEnhancerActive = false
		volumeBoostProcessor.gainDb = 0f
		lastAudioEncoding = C.ENCODING_INVALID
		isOffloadActive = false
		isPcmOutput = true
	}

	private fun applyVolumeBoost() {
		if (!isPcmOutput) {
			Timber.d("Audio output is passthrough/offload (encoding=$lastAudioEncoding offload=$isOffloadActive); volume boost disabled")
			volumeBoostProcessor.gainDb = 0f
			return
		}

		val gainDb = if (volumeBoostDb >= ACTIVE_GAIN_EPSILON_DB) volumeBoostDb else 0f
		volumeBoostProcessor.gainDb = gainDb
		Timber.d("Applied PCM processor volume boost: $gainDb dB")
	}

	private fun applyNormalizationGain() {
		if (!isPcmOutput) {
			disableLoudnessEnhancer()
			return
		}

		val enhancer = loudnessEnhancer
		val targetGain = normalizationGain
			?.times(MILLIBELS_PER_DB)
			?.roundToInt()
			?.takeIf { it != 0 }

		if (enhancer == null || targetGain == null) {
			disableLoudnessEnhancer()
			return
		}

		val result = runCatching {
			enhancer.setTargetGain(targetGain)
			enhancer.setEnabled(true)
		}
		val status = result.getOrNull()
		if (result.isSuccess && status == AudioEffect.SUCCESS) {
			Timber.d("Applied LoudnessEnhancer normalization gain: ${normalizationGain} dB ($targetGain mB)")
			isLoudnessEnhancerActive = true
		} else {
			Timber.w(
				result.exceptionOrNull(),
				"LoudnessEnhancer unavailable/rejected normalization gain (status=$status)",
			)
			disableLoudnessEnhancer()
		}
	}

	private fun disableLoudnessEnhancer() {
		isLoudnessEnhancerActive = false
		val enhancer = loudnessEnhancer ?: return
		runCatching {
			enhancer.setTargetGain(0)
			enhancer.setEnabled(false)
		}.onFailure { error ->
			Timber.w(error, "Failed to disable LoudnessEnhancer")
		}
	}
}
