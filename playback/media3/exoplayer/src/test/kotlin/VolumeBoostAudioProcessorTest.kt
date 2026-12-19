package org.jellyfin.playback.media3.exoplayer

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class VolumeBoostAudioProcessorTest : FunSpec({
	test("0 dB passes 16-bit PCM samples through unchanged") {
		val processor = VolumeBoostAudioProcessor()
		processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
		processor.flush()
		processor.gainDb = 0f

		val input = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).apply {
			putShort(1000)
			putShort(-2000)
			flip()
		}

		processor.queueInput(input)
		val output = processor.getOutput()

		output.remaining() shouldBe 4
		output.getShort() shouldBe 1000.toShort()
		output.getShort() shouldBe (-2000).toShort()
	}

	test("+15 dB amplifies quiet 16-bit PCM samples by ~5.623x") {
		val processor = VolumeBoostAudioProcessor()
		processor.configure(AudioProcessor.AudioFormat(48_000, 6, C.ENCODING_PCM_16BIT))
		processor.flush()
		processor.gainDb = 15f

		val input = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).apply {
			putShort(1000)
			putShort(-1000)
			flip()
		}

		processor.queueInput(input)
		val output = processor.getOutput()

		val first = output.getShort().toInt()
		val second = output.getShort().toInt()
		// 1000 * 10^(15/20) = 5623.4 -> ~5623
		first shouldBe 5623
		second shouldBe -5623
	}

	test("+20 dB applies soft limiter to prevent digital wrap-around clipping") {
		val processor = VolumeBoostAudioProcessor()
		processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT))
		processor.flush()
		processor.gainDb = 20f

		val input = ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder()).apply {
			putFloat(0.5f)
			putFloat(-0.9f)
			flip()
		}

		processor.queueInput(input)
		val output = processor.getOutput()

		val first = output.getFloat()
		val second = output.getFloat()
		first shouldBeGreaterThan 0.9f
		(first < 1.0f) shouldBe true
		(abs(second) < 1.0f) shouldBe true
		(second < -0.9f) shouldBe true
	}
})
