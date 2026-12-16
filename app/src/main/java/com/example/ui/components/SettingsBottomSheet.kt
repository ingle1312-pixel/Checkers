package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserSettings
import com.example.game.BoardThemeId
import com.example.ui.screens.BoardThemeSwatch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: UserSettings,
    onSelectBoardTheme: (BoardThemeId) -> Unit,
    onToggleForcedCapture: (Boolean) -> Unit,
    onToggleFlyingKings: (Boolean) -> Unit,
    onToggleShowMoveHints: (Boolean) -> Unit,
    onToggleShowCoordinates: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Board Finish Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.board_finish),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BoardThemeSwatch(
                        themeId = BoardThemeId.WALNUT,
                        label = "Walnut",
                        selected = settings.boardTheme == BoardThemeId.WALNUT,
                        onClick = { onSelectBoardTheme(BoardThemeId.WALNUT) },
                        modifier = Modifier.weight(1f)
                    )
                    BoardThemeSwatch(
                        themeId = BoardThemeId.EMERALD,
                        label = "Emerald",
                        selected = settings.boardTheme == BoardThemeId.EMERALD,
                        onClick = { onSelectBoardTheme(BoardThemeId.EMERALD) },
                        modifier = Modifier.weight(1f)
                    )
                    BoardThemeSwatch(
                        themeId = BoardThemeId.SLATE,
                        label = "Slate",
                        selected = settings.boardTheme == BoardThemeId.SLATE,
                        onClick = { onSelectBoardTheme(BoardThemeId.SLATE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            SettingsSwitchRow(
                title = stringResource(R.string.rule_forced_capture),
                description = stringResource(R.string.rule_forced_capture_desc),
                checked = settings.rules.forcedCapture,
                onCheckedChange = onToggleForcedCapture,
                testTag = "switch_forced_capture"
            )

            SettingsSwitchRow(
                title = stringResource(R.string.rule_flying_kings),
                description = stringResource(R.string.rule_flying_kings_desc),
                checked = settings.rules.flyingKings,
                onCheckedChange = onToggleFlyingKings,
                testTag = "switch_flying_kings"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            SettingsSwitchRow(
                title = stringResource(R.string.pref_show_hints),
                description = stringResource(R.string.pref_show_hints_desc),
                checked = settings.showMoveHints,
                onCheckedChange = onToggleShowMoveHints,
                testTag = "switch_move_hints"
            )

            SettingsSwitchRow(
                title = stringResource(R.string.pref_coordinates),
                description = stringResource(R.string.pref_coordinates_desc),
                checked = settings.showCoordinates,
                onCheckedChange = onToggleShowCoordinates,
                testTag = "switch_coordinates"
            )

            SettingsSwitchRow(
                title = stringResource(R.string.pref_haptics),
                description = stringResource(R.string.pref_haptics_desc),
                checked = settings.hapticsEnabled,
                onCheckedChange = onToggleHaptics,
                testTag = "switch_haptics"
            )

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
