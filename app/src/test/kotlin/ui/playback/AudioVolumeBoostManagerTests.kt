package org.jellyfin.androidtv.ui.playback

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.jellyfin.androidtv.preference.UserPreferences

class AudioVolumeBoostManagerTests : FunSpec({
	test("defaults to 0 dB when preference is 0") {
		val prefs = mockk<UserPreferences>(relaxed = true) {
			every { get(UserPreferences.audioVolumeBoost) } returns 0f
		}

		val manager = AudioVolumeBoostManager(prefs)

		manager.getCurrentBoostDb() shouldBe (0f plusOrMinus 0.001f)
		manager.boostDb.value shouldBe (0f plusOrMinus 0.001f)
	}

	test("clamps values between 0 dB and +20 dB and persists to UserPreferences") {
		val prefs = mockk<UserPreferences>(relaxed = true) {
			every { get(UserPreferences.audioVolumeBoost) } returns 0f
			justRun { set(UserPreferences.audioVolumeBoost, any()) }
		}

		val manager = AudioVolumeBoostManager(prefs)

		manager.setBoostDb(15f)
		manager.getCurrentBoostDb() shouldBe (15f plusOrMinus 0.001f)
		verify { prefs[UserPreferences.audioVolumeBoost] = 15f }

		manager.setBoostDb(35f)
		manager.getCurrentBoostDb() shouldBe (20f plusOrMinus 0.001f)
		verify { prefs[UserPreferences.audioVolumeBoost] = 20f }

		manager.setBoostDb(-5f)
		manager.getCurrentBoostDb() shouldBe (0f plusOrMinus 0.001f)
		verify { prefs[UserPreferences.audioVolumeBoost] = 0f }
	}
})
