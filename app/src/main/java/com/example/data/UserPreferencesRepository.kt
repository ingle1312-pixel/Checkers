package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.AiDifficulty
import com.example.game.BoardThemeId
import com.example.game.GameRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.checkersDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "crown_checkers_prefs"
)

data class UserSettings(
    val boardTheme: BoardThemeId = BoardThemeId.WALNUT,
    val rules: GameRules = GameRules(forcedCapture = true, flyingKings = false),
    val showMoveHints: Boolean = true,
    val showCoordinates: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val defaultDifficulty: AiDifficulty = AiDifficulty.CLUB
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val BOARD_THEME = stringPreferencesKey("board_theme")
        val FORCED_CAPTURE = booleanPreferencesKey("forced_capture")
        val FLYING_KINGS = booleanPreferencesKey("flying_kings")
        val SHOW_MOVE_HINTS = booleanPreferencesKey("show_move_hints")
        val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_DIFFICULTY = stringPreferencesKey("default_difficulty")
    }

    val settingsFlow: Flow<UserSettings> = context.checkersDataStore.data.map { prefs ->
        val theme = prefs[Keys.BOARD_THEME]?.let { name ->
            runCatching { BoardThemeId.valueOf(name) }.getOrNull()
        } ?: BoardThemeId.WALNUT

        val difficulty = prefs[Keys.DEFAULT_DIFFICULTY]?.let { name ->
            runCatching { AiDifficulty.valueOf(name) }.getOrNull()
        } ?: AiDifficulty.CLUB

        UserSettings(
            boardTheme = theme,
            rules = GameRules(
                forcedCapture = prefs[Keys.FORCED_CAPTURE] ?: true,
                flyingKings = prefs[Keys.FLYING_KINGS] ?: false
            ),
            showMoveHints = prefs[Keys.SHOW_MOVE_HINTS] ?: true,
            showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            defaultDifficulty = difficulty
        )
    }

    suspend fun updateBoardTheme(theme: BoardThemeId) {
        context.checkersDataStore.edit { it[Keys.BOARD_THEME] = theme.name }
    }

    suspend fun updateForcedCapture(enabled: Boolean) {
        context.checkersDataStore.edit { it[Keys.FORCED_CAPTURE] = enabled }
    }

    suspend fun updateFlyingKings(enabled: Boolean) {
        context.checkersDataStore.edit { it[Keys.FLYING_KINGS] = enabled }
    }

    suspend fun updateShowMoveHints(enabled: Boolean) {
        context.checkersDataStore.edit { it[Keys.SHOW_MOVE_HINTS] = enabled }
    }

    suspend fun updateShowCoordinates(enabled: Boolean) {
        context.checkersDataStore.edit { it[Keys.SHOW_COORDINATES] = enabled }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.checkersDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateDefaultDifficulty(difficulty: AiDifficulty) {
        context.checkersDataStore.edit { it[Keys.DEFAULT_DIFFICULTY] = difficulty.name }
    }
}
