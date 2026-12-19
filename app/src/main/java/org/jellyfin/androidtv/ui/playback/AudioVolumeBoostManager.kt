package org.jellyfin.androidtv.ui.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.playback.media3.exoplayer.ExoPlayerAudioPipeline

/**
 * Coordinates the persisted user audio volume amplification (0 to +20 dB) across
 * settings and active playback instances.
 */
class AudioVolumeBoostManager(
	private val userPreferences: UserPreferences,
) {
	private val _boostDb = MutableStateFlow(
		userPreferences[UserPreferences.audioVolumeBoost].coerceIn(
			ExoPlayerAudioPipeline.MIN_VOLUME_BOOST_DB,
			ExoPlayerAudioPipeline.MAX_VOLUME_BOOST_DB,
		)
	)
	val boostDb: StateFlow<Float> = _boostDb.asStateFlow()

	fun getCurrentBoostDb(): Float = _boostDb.value

	fun setBoostDb(db: Float) {
		val clamped = db.coerceIn(
			ExoPlayerAudioPipeline.MIN_VOLUME_BOOST_DB,
			ExoPlayerAudioPipeline.MAX_VOLUME_BOOST_DB,
		)
		if (_boostDb.value != clamped) {
			_boostDb.value = clamped
		}
		userPreferences[UserPreferences.audioVolumeBoost] = clamped
	}
}
