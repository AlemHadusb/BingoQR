package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bingoDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "bingo_guard_prefs")

enum class AppRole {
  UNSELECTED,
  ADMIN,
  REGISTRAR,
}

data class UserPreferencesState(
  val role: AppRole = AppRole.UNSELECTED,
  val registrarName: String = "",
  val serverIp: String = "",
  val serverPort: Int = 8080,
  val adminPin: String = "1234",
  val roundNumber: Int = 1,
)

class LocalPreferences(private val context: Context) {
  private object Keys {
    val ROLE = stringPreferencesKey("app_role")
    val REGISTRAR_NAME = stringPreferencesKey("registrar_name")
    val SERVER_IP = stringPreferencesKey("server_ip")
    val SERVER_PORT = intPreferencesKey("server_port")
    val ADMIN_PIN = stringPreferencesKey("admin_pin")
    val ROUND_NUMBER = intPreferencesKey("round_number")
  }

  val preferencesFlow: Flow<UserPreferencesState> =
    context.bingoDataStore.data.map { prefs ->
      val roleStr = prefs[Keys.ROLE] ?: AppRole.UNSELECTED.name
      val role = runCatching { AppRole.valueOf(roleStr) }.getOrDefault(AppRole.UNSELECTED)
      UserPreferencesState(
        role = role,
        registrarName = prefs[Keys.REGISTRAR_NAME] ?: "",
        serverIp = prefs[Keys.SERVER_IP] ?: "",
        serverPort = prefs[Keys.SERVER_PORT] ?: 8080,
        adminPin = prefs[Keys.ADMIN_PIN] ?: "1234",
        roundNumber = prefs[Keys.ROUND_NUMBER] ?: 1,
      )
    }

  suspend fun setRole(role: AppRole) {
    context.bingoDataStore.edit { it[Keys.ROLE] = role.name }
  }

  suspend fun saveRegistrarConfig(name: String, serverIp: String, serverPort: Int) {
    context.bingoDataStore.edit { prefs ->
      prefs[Keys.REGISTRAR_NAME] = name.trim()
      prefs[Keys.SERVER_IP] = serverIp.trim()
      prefs[Keys.SERVER_PORT] = serverPort
    }
  }

  suspend fun updateAdminPin(newPin: String) {
    context.bingoDataStore.edit { it[Keys.ADMIN_PIN] = newPin.trim() }
  }

  suspend fun incrementRoundNumber(): Int {
    var nextRound = 1
    context.bingoDataStore.edit { prefs ->
      val current = prefs[Keys.ROUND_NUMBER] ?: 1
      nextRound = current + 1
      prefs[Keys.ROUND_NUMBER] = nextRound
    }
    return nextRound
  }
}
