package org.jellyfin.androidtv.ui.player.video

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.ui.base.Icon
import org.jellyfin.androidtv.ui.base.Text
import org.jellyfin.androidtv.ui.base.button.Button
import org.jellyfin.androidtv.ui.base.button.IconButton
import org.jellyfin.androidtv.ui.base.form.RangeControl
import org.jellyfin.androidtv.ui.base.popover.Popover
import org.jellyfin.androidtv.ui.playback.AudioVolumeBoostManager
import org.jellyfin.playback.media3.exoplayer.ExoPlayerAudioPipeline
import org.koin.compose.koinInject
import kotlin.math.roundToInt

private val PopoverOffset = DpOffset(0.dp, (-8).dp)
private val PopoverWidth = 320.dp
private val PopoverPadding = 16.dp
private val SliderHeight = 4.dp

@Composable
fun VolumeBoostButton(
	audioVolumeBoostManager: AudioVolumeBoostManager = koinInject(),
) = Box {
	var expanded by remember { mutableStateOf(false) }
	val boostDb by audioVolumeBoostManager.boostDb.collectAsState()
	val boostDbInt = boostDb.roundToInt()

	IconButton(
		onClick = { expanded = true },
	) {
		Icon(
			imageVector = ImageVector.vectorResource(R.drawable.ic_volume_boost),
			contentDescription = stringResource(R.string.lbl_volume_amplification),
		)
	}

	Popover(
		expanded = expanded,
		onDismissRequest = { expanded = false },
		alignment = Alignment.TopCenter,
		offset = PopoverOffset
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(12.dp),
			modifier = Modifier
				.width(PopoverWidth)
				.padding(PopoverPadding)
		) {
			Row(
				verticalAlignment = Alignment.CenterVertically,
				modifier = Modifier.fillMaxWidth()
			) {
				Text(
					text = stringResource(R.string.lbl_volume_amplification),
					modifier = Modifier.weight(1f),
				)
				Text(
					text = if (boostDbInt > 0) {
						stringResource(R.string.volume_boost_db_positive, boostDbInt)
					} else {
						stringResource(R.string.volume_boost_db_zero)
					},
				)
			}

			RangeControl(
				modifier = Modifier
					.fillMaxWidth()
					.height(SliderHeight),
				min = ExoPlayerAudioPipeline.MIN_VOLUME_BOOST_DB,
				max = ExoPlayerAudioPipeline.MAX_VOLUME_BOOST_DB,
				stepForward = 1f,
				value = boostDb,
				onValueChange = { audioVolumeBoostManager.setBoostDb(it.roundToInt().toFloat()) }
			)

			Button(
				onClick = { audioVolumeBoostManager.setBoostDb(0f) },
			) {
				Text(stringResource(R.string.lbl_volume_boost_reset))
			}
		}
	}
}
