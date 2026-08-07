package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfile(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 100,
    val maxHealthLevel: Int = 1, // Upgrade tier: 1 to 5
    val damageLevel: Int = 1,    // Upgrade tier: 1 to 5
    val slowMoLevel: Int = 1,    // Upgrade tier: 1 to 5
    val unlockedGuns: String = "PISTOL", // Comma-separated list of unlocked GunTypes
    val equippedGun: String = "PISTOL",
    val unlockedSkins: String = "CARBON", // Comma-separated list of skins
    val equippedSkin: String = "CARBON",
    val highestStoryLevel: Int = 1, // Progress tracking
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true
)

@Entity(tableName = "high_scores")
data class HighScore(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val mode: String, // STORY, SURVIVAL, ZOMBIE, MULTIPLAYER
    val score: Int,
    val date: Long = System.currentTimeMillis()
)
