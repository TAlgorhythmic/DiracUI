package me.algorhythmics.diracui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.AttributeSet
import android.util.Log
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.VerticalSlider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import se.dirac.acs.api.Device
import se.dirac.acs.api.UsecaseItem

@Composable
fun EqSlider(gain: Float, onGainChange: (gain: Float) -> Unit) {
	val state = rememberSliderState(
		value = gain,
		steps = 95,
		trackRange = -12f..12f
	)

    VerticalSlider(
		state = state,
		onValueChangeFinished = { onGainChange(state.value) },
		onValueChange = { newValue -> state.value = newValue },
		modifier = Modifier.width(6.dp)
	)
}

@Composable
fun EqBands(bands: FloatArray, onBandChange: (index: Int, gain: Float) -> Unit) {
    BoxWithConstraints {
		val fits = ((bands.size * 6) + ((bands.size - 1) * 6)).dp <= maxWidth

        Row(
			modifier = Modifier
				.horizontalScroll(rememberScrollState())
				.widthIn(min = maxWidth),
				horizontalArrangement = if (fits) Arrangement.SpaceBetween else Arrangement.spacedBy(6.dp)

		) {
			for (i in bands.indices) {
                Column(
					verticalArrangement = Arrangement.spacedBy(2.dp),
					horizontalAlignment = Alignment.CenterHorizontally,
				) {
					EqSlider(
						gain = bands[i],
						onGainChange = { gain -> onBandChange(i, gain) }
					)
                    Text(text = bands[i].toString())
				}
			}
		}
	}
}

@Composable
fun <T> Selector(name: String, selected: Int = 0, items: List<T>, renderText: (T) -> String, onSelect: (T) -> Unit) {
	var selected by remember { mutableStateOf(selected) }
	var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
		Button(
			contentPadding = PaddingValues(12.dp),
			onClick = { expanded = true },
			modifier = Modifier.fillMaxWidth()
		) {
			Row(
				horizontalArrangement = Arrangement.SpaceBetween,
				verticalAlignment = Alignment.CenterVertically,
			) {
				Text(text = "$name: ${renderText(items[selected])}", fontSize = 1.2f.em)

			}
		}
		DropdownMenu(
			expanded = expanded,
			onDismissRequest = { expanded = false },
			modifier = Modifier.padding(8.dp)
		) {
			for (i in items.indices) {
                DropdownMenuItem(
					text = { Text(renderText(items[i])) },
					onClick = {
						selected = i
						onSelect(items[i])
					}
				)
			}
		}
	}
}

@Composable
fun Switcher(initial: Boolean = false, name: String, open: (() -> Unit)? = null, callback: (Boolean) -> Unit) {
	var checked by remember { mutableStateOf(initial) }

	val toggle = { newValue: Boolean ->
		checked = newValue
		callback(newValue)
	}

    Button(
		onClick = (open ?: { toggle(!checked) }),
		modifier = Modifier.fillMaxWidth(),
		contentPadding = PaddingValues(12.dp),
		content = {
			Row(
				horizontalArrangement = Arrangement.spacedBy(12.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Text(text = name, fontSize = 1.2f.em)
                Spacer(Modifier.weight(1.0f))

				if (open != null) {
					VerticalDivider()
				}

				Switch(
					checked = checked,
					onCheckedChange = toggle,
				)
			}
		}
	)
}

fun toast(msg: String) {
	MainActivity.getActiveUi()?.apply { runOnUiThread { Toast.makeText(this, msg, Toast.LENGTH_LONG).show() } }
}

fun toastError(status: Bundle) {
	if (status.containsKey(Keys.EXCEPTION_OCCURRED) && status.getChar(Keys.EXCEPTION_OCCURRED) == 'Y') {
		val clazz = status.getString(Keys.CAUSE_CLASS)
		val message = status.getString(Keys.CAUSE_MESSAGE)
		val msg = "$clazz: $message"
		Log.e("ServiceError", msg)
		toast(msg)
	}
}

fun composeUi(ui: MainActivity): UiElements {
	// Switches
	val	diracEnabled = switcher(ui, "Dirac HD") {newValue: Boolean ->
		currentSettings.enabled = newValue
		updateSettings(currentSettings)
	}
	val device = Selector(ui, { dev: Device -> dev.name }) {newDevice: Device ->
		currentSettings.device = newDevice
		if (newDevice.id >= 0 && newDevice.filters.isNotEmpty())
			currentSettings.filter = newDevice.filters[0]
		updateSettings(currentSettings)
	}
	val usecase = Selector(ui, { uc: UsecaseItem -> uc.name }) {newUsecase: UsecaseItem ->
		currentSettings.filter.usecase = newUsecase
		updateSettings(currentSettings)
	}
	val filterEnabled = switcher(ui, "Enable Filter") {newValue: Boolean ->
		currentSettings.filterEnabled = newValue
		updateSettings(currentSettings)
	}
	val sfxEnabled = switcher(ui, "Enable SFX") {newValue: Boolean ->
		currentSettings.sfxEnabled = newValue
		updateSettings(currentSettings)
	}
	val gameMode = switcher(ui, "Enable GameMode") {newValue: Boolean ->
		currentSettings.gamemodeEnabled = newValue
		updateSettings(currentSettings)
	}
	val eqEnabled = switcher(ui, "Enable Equalizer") { newValue: Boolean ->
		currentSettings.eqEnabled = newValue
		updateSettings(currentSettings)
	}
	val equalizer = EqBands(ui, currentSettings.eqBands.size) { i: Int, gain: Float ->
		currentSettings.eqBands[i] = gain
		updateSettings(currentSettings)
	}
	val stereoWidthTitle = TextView(ui).apply { text = "Stereo Width" }
	val stereoWidth = seekBar(ui) { newValue: Float ->
		currentSettings.stereoWidth = newValue
		updateSettings(currentSettings)
	}
	val tonalBalanceTitle = TextView(ui).apply { text = "Tonal Balance" }
	val tonalBalance = seekBar(ui) { newValue: Float ->
		currentSettings.tonalBalance = newValue
		updateSettings(currentSettings)
	}
	val loudnessTitle = TextView(ui).apply { text = "Loudness" }
	val loudness = seekBar(ui) { newValue: Float ->
		currentSettings.loudness = newValue
		updateSettings(currentSettings)
	}

	val content = LinearLayout(ui).apply {
		orientation = LinearLayout.VERTICAL
		dividerDrawable = GradientDrawable().apply { setSize(0, ui.dp(12)) }
		showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
	}

	// Append all components
	content.addView(diracEnabled)
	content.addView(device)
	content.addView(usecase)
	content.addView(filterEnabled)
	content.addView(sfxEnabled)
	content.addView(gameMode)
	content.addView(eqEnabled)
	content.addView(equalizer)
	content.addView(stereoWidthTitle)
	content.addView(stereoWidth)
	content.addView(tonalBalanceTitle)
	content.addView(tonalBalance)
	content.addView(loudnessTitle)
	content.addView(loudness)

	val view = ScrollView(ui).apply {
		fitsSystemWindows = true
		clipToPadding = true
		setPadding(ui.dp(16), ui.dp(16), ui.dp(16), ui.dp(16))
		addView(content)
	}

	return UiElements(
		diracEnabled,
		filterEnabled,
		sfxEnabled,
		eqEnabled,
		equalizer,
		stereoWidth,
		tonalBalance,
		loudness,
		device,
		usecase,
		gameMode,
		view
	)
}
