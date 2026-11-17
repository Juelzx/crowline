package io.github.juelzx.crowline.feature.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.juelzx.crowline.core.model.UnitSystem

/** Metric or imperial; applies to every distance in the app, in the notification and in speech. */
@Composable
internal fun UnitsSection(selected: UnitSystem, onSelect: (UnitSystem) -> Unit) {
    SettingsCard(title = stringResource(R.string.feature_settings_units_section)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            UnitSystem.entries.forEachIndexed { index, unitSystem ->
                SegmentedButton(
                    selected = unitSystem == selected,
                    onClick = { onSelect(unitSystem) },
                    shape = SegmentedButtonDefaults.itemShape(index, UnitSystem.entries.size),
                    label = {
                        Text(
                            stringResource(
                                when (unitSystem) {
                                    UnitSystem.METRIC -> R.string.feature_settings_units_metric
                                    UnitSystem.IMPERIAL -> R.string.feature_settings_units_imperial
                                },
                            ),
                        )
                    },
                )
            }
        }
    }
}
