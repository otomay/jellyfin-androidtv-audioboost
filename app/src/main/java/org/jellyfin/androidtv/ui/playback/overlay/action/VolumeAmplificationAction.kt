package org.jellyfin.androidtv.ui.playback.overlay.action

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.ui.playback.PlaybackController
import org.jellyfin.androidtv.ui.playback.overlay.CustomPlaybackTransportControlGlue
import org.jellyfin.androidtv.ui.playback.overlay.VideoPlayerAdapter
import kotlin.math.roundToInt

class VolumeAmplificationAction(
	context: Context,
	customPlaybackTransportControlGlue: CustomPlaybackTransportControlGlue,
) : CustomAction(context, customPlaybackTransportControlGlue) {
	companion object {
		private const val MIN_DB = 0
		private const val MAX_DB = 20
		private const val POPUP_MARGIN_DP = 16
		private const val POPUP_ELEVATION_PX = 16f
	}

	private var popup: PopupWindow? = null

	init {
		initializeWithIcon(R.drawable.ic_volume_boost)
	}

	@SuppressLint("InflateParams")
	override fun handleClickAction(
		playbackController: PlaybackController,
		videoPlayerAdapter: VideoPlayerAdapter,
		context: Context,
		view: View,
	) {
		videoPlayerAdapter.leanbackOverlayFragment.setFading(false)
		dismissPopup()

		val popupView = LayoutInflater.from(context).inflate(R.layout.popup_volume_boost, null)
		val valueText = popupView.findViewById<TextView>(R.id.volume_boost_value)
		val statusText = popupView.findViewById<TextView>(R.id.volume_boost_status)
		val seekBar = popupView.findViewById<SeekBar>(R.id.volume_boost_seekbar)
		val resetButton = popupView.findViewById<Button>(R.id.volume_boost_reset)

		val updateDisplay: (Int) -> Unit = { db ->
			updatePopupDisplay(context, playbackController, valueText, statusText, db)
		}
		val applyBoost: (Int) -> Unit = { db ->
			val clamped = db.coerceIn(MIN_DB, MAX_DB)
			playbackController.setVolumeBoostDb(clamped.toFloat())
			updateDisplay(clamped)
		}

		val initialDb = playbackController.volumeBoostDb.roundToInt().coerceIn(MIN_DB, MAX_DB)
		seekBar.max = MAX_DB
		seekBar.progress = initialDb
		updateDisplay(initialDb)

		configureSeekBar(seekBar, applyBoost, updateDisplay)
		resetButton.setOnClickListener {
			seekBar.progress = MIN_DB
			applyBoost(MIN_DB)
			seekBar.requestFocus()
		}

		val popupWindow = createPopupWindow(popupView, videoPlayerAdapter)
		popup = popupWindow
		showPopupAboveAnchor(context, popupWindow, popupView, view)
		seekBar.post { seekBar.requestFocus() }
	}

	private fun updatePopupDisplay(
		context: Context,
		playbackController: PlaybackController,
		valueText: TextView,
		statusText: TextView,
		db: Int,
	) {
		valueText.text = if (db > 0) {
			context.getString(R.string.volume_boost_db_positive, db)
		} else {
			context.getString(R.string.volume_boost_db_zero)
		}
		valueText.setTextColor(
			ContextCompat.getColor(
				context,
				if (db > 0) R.color.jellyfin_blue else R.color.white,
			)
		)
		statusText.setText(
			if (playbackController.isAudioPassthroughOrOffloadActive) R.string.volume_boost_status_passthrough
			else R.string.volume_boost_status_pcm
		)
	}

	private fun configureSeekBar(
		seekBar: SeekBar,
		applyBoost: (Int) -> Unit,
		updateDisplay: (Int) -> Unit,
	) {
		seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
			override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
				if (fromUser) applyBoost(progress) else updateDisplay(progress)
			}

			override fun onStartTrackingTouch(bar: SeekBar?) = Unit
			override fun onStopTrackingTouch(bar: SeekBar?) = Unit
		})

		seekBar.setOnKeyListener { _, keyCode, event ->
			handleSeekBarKey(seekBar, keyCode, event, applyBoost)
		}
	}

	private fun handleSeekBarKey(
		seekBar: SeekBar,
		keyCode: Int,
		event: KeyEvent,
		applyBoost: (Int) -> Unit,
	): Boolean {
		if (event.action == KeyEvent.ACTION_UP) {
			val isConfirm = keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER
			if (isConfirm) dismissPopup()
			return isConfirm
		}
		if (event.action != KeyEvent.ACTION_DOWN) return false

		val delta = when (keyCode) {
			KeyEvent.KEYCODE_DPAD_LEFT -> -1
			KeyEvent.KEYCODE_DPAD_RIGHT -> 1
			KeyEvent.KEYCODE_DPAD_CENTER,
			KeyEvent.KEYCODE_ENTER -> return true
			else -> return false
		}

		val next = (seekBar.progress + delta).coerceIn(MIN_DB, MAX_DB)
		if (next != seekBar.progress) {
			seekBar.progress = next
			applyBoost(next)
		}
		return true
	}

	private fun createPopupWindow(
		popupView: View,
		videoPlayerAdapter: VideoPlayerAdapter,
	): PopupWindow = PopupWindow(
		popupView,
		ViewGroup.LayoutParams.WRAP_CONTENT,
		ViewGroup.LayoutParams.WRAP_CONTENT,
		true,
	).apply {
		setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
		isOutsideTouchable = true
		elevation = POPUP_ELEVATION_PX
		setOnDismissListener {
			videoPlayerAdapter.leanbackOverlayFragment.setFading(true)
			popup = null
		}
	}

	private fun showPopupAboveAnchor(
		context: Context,
		popupWindow: PopupWindow,
		popupView: View,
		anchor: View,
	) {
		val marginPx = (POPUP_MARGIN_DP * context.resources.displayMetrics.density).roundToInt()
		popupView.measure(
			View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
			View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
		)
		val anchorLocation = IntArray(2)
		anchor.getLocationOnScreen(anchorLocation)
		val screenWidth = context.resources.displayMetrics.widthPixels
		val x = (anchorLocation[0] + anchor.width / 2 - popupView.measuredWidth / 2)
			.coerceIn(marginPx, (screenWidth - popupView.measuredWidth - marginPx).coerceAtLeast(marginPx))
		val y = (anchorLocation[1] - popupView.measuredHeight - marginPx).coerceAtLeast(marginPx)
		popupWindow.showAtLocation(anchor, Gravity.NO_GRAVITY, x, y)
	}

	fun dismissPopup() {
		popup?.dismiss()
		popup = null
	}
}
