package org.jellyfin.playback.media3.exoplayer

import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import androidx.media3.common.C
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify

class ExoPlayerAudioPipelineTest : FunSpec({
	test("0 dB boost keeps processor at 0 dB and LoudnessEnhancer disabled") {
		val enhancer = mockk<LoudnessEnhancer>(relaxed = true) {
			every { setEnabled(any()) } returns AudioEffect.SUCCESS
			justRun { setTargetGain(any()) }
		}
		val pipeline = ExoPlayerAudioPipeline { enhancer }
		pipeline.setAudioSessionId(42)
		pipeline.onAudioTrackInitialized(C.ENCODING_PCM_16BIT, offload = false)
		pipeline.volumeBoostDb = 0f

		verify { enhancer.setEnabled(false) }
		pipeline.isLoudnessEnhancerActive shouldBe false
		(pipeline.audioProcessor as VolumeBoostAudioProcessor).gainDb shouldBe (0f plusOrMinus 0.001f)
	}

	test("+15 dB applies +15 dB on the PCM processor for decoded PCM output") {
		val enhancer = mockk<LoudnessEnhancer>(relaxed = true) {
			every { setEnabled(true) } returns AudioEffect.SUCCESS
			justRun { setTargetGain(any()) }
		}
		val pipeline = ExoPlayerAudioPipeline { enhancer }
		pipeline.setAudioSessionId(42)
		pipeline.onAudioTrackInitialized(C.ENCODING_PCM_16BIT, offload = false)
		pipeline.volumeBoostDb = 15f

		pipeline.isPassthroughOrOffloadActive() shouldBe false
		pipeline.isLoudnessEnhancerActive shouldBe false
		(pipeline.audioProcessor as VolumeBoostAudioProcessor).gainDb shouldBe (15f plusOrMinus 0.001f)
	}

	test("normalization gain still uses LoudnessEnhancer alongside PCM volume boost") {
		val enhancer = mockk<LoudnessEnhancer>(relaxed = true) {
			every { setEnabled(true) } returns AudioEffect.SUCCESS
			justRun { setTargetGain(any()) }
		}
		val pipeline = ExoPlayerAudioPipeline { enhancer }
		pipeline.setAudioSessionId(42)
		pipeline.onAudioTrackInitialized(C.ENCODING_PCM_16BIT, offload = false)
		pipeline.normalizationGain = -5f
		pipeline.volumeBoostDb = 15f

		verify { enhancer.setTargetGain(-500) }
		verify { enhancer.setEnabled(true) }
		pipeline.isLoudnessEnhancerActive shouldBe true
		(pipeline.audioProcessor as VolumeBoostAudioProcessor).gainDb shouldBe (15f plusOrMinus 0.001f)
	}

	test("compressed passthrough and audio offload bypass gain processing") {
		val enhancer = mockk<LoudnessEnhancer>(relaxed = true) {
			every { setEnabled(any()) } returns AudioEffect.SUCCESS
			justRun { setTargetGain(any()) }
		}
		val pipeline = ExoPlayerAudioPipeline { enhancer }
		pipeline.setAudioSessionId(42)
		pipeline.volumeBoostDb = 15f

		pipeline.onAudioTrackInitialized(C.ENCODING_AC3, offload = false)
		pipeline.isPassthroughOrOffloadActive() shouldBe true
		pipeline.isLoudnessEnhancerActive shouldBe false
		(pipeline.audioProcessor as VolumeBoostAudioProcessor).gainDb shouldBe (0f plusOrMinus 0.001f)

		pipeline.onAudioTrackInitialized(C.ENCODING_AAC_LC, offload = true)
		pipeline.isPassthroughOrOffloadActive() shouldBe true
		pipeline.isLoudnessEnhancerActive shouldBe false
		(pipeline.audioProcessor as VolumeBoostAudioProcessor).gainDb shouldBe (0f plusOrMinus 0.001f)

		// Switch back to decoded PCM (e.g. after rebuilding the player) re-applies the boost.
		pipeline.onAudioTrackInitialized(C.ENCODING_PCM_16BIT, offload = false)
		pipeline.isPassthroughOrOffloadActive() shouldBe false
		(pipeline.audioProcessor as VolumeBoostAudioProcessor).gainDb shouldBe (15f plusOrMinus 0.001f)
	}

	test("volume boost keeps working when LoudnessEnhancer fails") {
		val enhancer = mockk<LoudnessEnhancer>(relaxed = true) {
			every { setEnabled(true) } returns AudioEffect.ERROR_INVALID_OPERATION
			every { setEnabled(false) } returns AudioEffect.SUCCESS
			justRun { setTargetGain(any()) }
		}
		val pipeline = ExoPlayerAudioPipeline { enhancer }
		pipeline.setAudioSessionId(42)
		pipeline.onAudioTrackInitialized(C.ENCODING_PCM_16BIT, offload = false)
		pipeline.normalizationGain = -5f
		pipeline.volumeBoostDb = 15f

		pipeline.isLoudnessEnhancerActive shouldBe false
		(pipeline.audioProcessor as VolumeBoostAudioProcessor).gainDb shouldBe (15f plusOrMinus 0.001f)
	}

	test("release resets boost processor and output state") {
		val enhancer = mockk<LoudnessEnhancer>(relaxed = true) {
			every { setEnabled(any()) } returns AudioEffect.SUCCESS
			justRun { setTargetGain(any()) }
		}
		val pipeline = ExoPlayerAudioPipeline { enhancer }
		pipeline.setAudioSessionId(42)
		pipeline.onAudioTrackInitialized(C.ENCODING_AC3, offload = true)
		pipeline.volumeBoostDb = 15f
		pipeline.release()

		pipeline.isPassthroughOrOffloadActive() shouldBe false
		pipeline.isLoudnessEnhancerActive shouldBe false
		(pipeline.audioProcessor as VolumeBoostAudioProcessor).gainDb shouldBe (0f plusOrMinus 0.001f)

		// Re-assigning the persisted boost after release re-arms the processor for the rebuilt player.
		pipeline.volumeBoostDb = 15f
		(pipeline.audioProcessor as VolumeBoostAudioProcessor).gainDb shouldBe (15f plusOrMinus 0.001f)
	}
})
