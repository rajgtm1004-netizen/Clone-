package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GameRepository

    val playerProfileFlow: StateFlow<PlayerProfile?>
    private val _highScoresFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
    val highScoresFlow: StateFlow<Map<String, Int>> = _highScoresFlow

    init {
        val database = GameDatabase.getDatabase(application)
        val dao = database.gameDao()
        repository = GameRepository(dao)

        playerProfileFlow = repository.playerProfile.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

        // Seed default profile if not present
        viewModelScope.launch {
            repository.playerProfile.collect { profile ->
                if (profile == null) {
                    repository.updateProfile(PlayerProfile())
                }
            }
        }

        // Live high score tracking across all modes
        listOf("STORY", "SURVIVAL", "ZOMBIE", "MULTIPLAYER").forEach { mode ->
            viewModelScope.launch {
                repository.getHighScores(mode).collect { list ->
                    val highest = list.firstOrNull()?.score ?: 0
                    val currentMap = _highScoresFlow.value.toMutableMap()
                    currentMap[mode] = highest
                    _highScoresFlow.value = currentMap
                }
            }
        }
    }

    fun addCoins(coins: Int) {
        viewModelScope.launch {
            playerProfileFlow.value?.let { profile ->
                repository.updateProfile(profile.copy(coins = profile.coins + coins))
            }
        }
    }

    fun spendCoins(cost: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            playerProfileFlow.value?.let { profile ->
                if (profile.coins >= cost) {
                    repository.updateProfile(profile.copy(coins = profile.coins - cost))
                    onSuccess()
                }
            }
        }
    }

    fun upgradeStat(statType: String) {
        viewModelScope.launch {
            playerProfileFlow.value?.let { profile ->
                val currentLvl = when (statType) {
                    "HP" -> profile.maxHealthLevel
                    "DMG" -> profile.damageLevel
                    else -> profile.slowMoLevel
                }
                if (currentLvl >= 5) return@launch

                val cost = getUpgradeCost(currentLvl)
                if (profile.coins >= cost) {
                    val updatedProfile = when (statType) {
                        "HP" -> profile.copy(maxHealthLevel = currentLvl + 1, coins = profile.coins - cost)
                        "DMG" -> profile.copy(damageLevel = currentLvl + 1, coins = profile.coins - cost)
                        else -> profile.copy(slowMoLevel = currentLvl + 1, coins = profile.coins - cost)
                    }
                    repository.updateProfile(updatedProfile)
                }
            }
        }
    }

    private fun getUpgradeCost(level: Int): Int {
        return when (level) {
            1 -> 50
            2 -> 120
            3 -> 250
            4 -> 450
            else -> 9999
        }
    }

    fun unlockWeapon(gun: GunType) {
        viewModelScope.launch {
            playerProfileFlow.value?.let { profile ->
                val unlocked = profile.unlockedGuns.split(",").toMutableSet()
                if (unlocked.contains(gun.name)) return@launch

                if (profile.coins >= gun.baseCost) {
                    unlocked.add(gun.name)
                    repository.updateProfile(
                        profile.copy(
                            coins = profile.coins - gun.baseCost,
                            unlockedGuns = unlocked.joinToString(",")
                        )
                    )
                }
            }
        }
    }

    fun equipWeapon(gun: GunType) {
        viewModelScope.launch {
            playerProfileFlow.value?.let { profile ->
                val unlocked = profile.unlockedGuns.split(",")
                if (unlocked.contains(gun.name)) {
                    repository.updateProfile(profile.copy(equippedGun = gun.name))
                }
            }
        }
    }

    fun unlockSkin(skin: SkinType) {
        viewModelScope.launch {
            playerProfileFlow.value?.let { profile ->
                val unlocked = profile.unlockedSkins.split(",").toMutableSet()
                if (unlocked.contains(skin.name)) return@launch

                if (profile.coins >= skin.cost) {
                    unlocked.add(skin.name)
                    repository.updateProfile(
                        profile.copy(
                            coins = profile.coins - skin.cost,
                            unlockedSkins = unlocked.joinToString(",")
                        )
                    )
                }
            }
        }
    }

    fun equipSkin(skin: SkinType) {
        viewModelScope.launch {
            playerProfileFlow.value?.let { profile ->
                val unlocked = profile.unlockedSkins.split(",")
                if (unlocked.contains(skin.name)) {
                    repository.updateProfile(profile.copy(equippedSkin = skin.name))
                }
            }
        }
    }

    fun saveHighScore(mode: String, score: Int) {
        viewModelScope.launch {
            repository.saveHighScore(HighScore(mode = mode, score = score))
        }
    }

    fun updateAudioSettings(sfx: Boolean, music: Boolean) {
        viewModelScope.launch {
            playerProfileFlow.value?.let { profile ->
                repository.updateProfile(profile.copy(sfxEnabled = sfx, musicEnabled = music))
                SoundManager.setSettings(sfx, music)
            }
        }
    }

    fun advanceStoryProgress(level: Int) {
        viewModelScope.launch {
            playerProfileFlow.value?.let { profile ->
                if (level > profile.highestStoryLevel) {
                    repository.updateProfile(profile.copy(highestStoryLevel = level))
                }
            }
        }
    }
}
