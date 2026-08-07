package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerProfile
import com.example.game.GunType
import com.example.game.SkinType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpgradeScreen(
    profile: PlayerProfile?,
    onBack: () -> Unit,
    onPurchaseUpgrade: (statType: String) -> Unit,
    onUnlockGun: (gun: GunType) -> Unit,
    onEquipGun: (gun: GunType) -> Unit,
    onUnlockSkin: (skin: SkinType) -> Unit,
    onEquipSkin: (skin: SkinType) -> Unit
) {
    val coins = profile?.coins ?: 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "TACTICAL UPGRADE LOCKER",
                        color = Color(0xFF00FFCC),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    Row(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF13131A))
                            .border(1.dp, Color(0xFFFFCC00), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Coins",
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$coins COINS",
                            color = Color(0xFFFFD700),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF06050A))
            )
        },
        containerColor = Color(0xFF030206)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(bottom = 30.dp)
        ) {
            // Section 1: Core Stats Upgrades
            item {
                Text(
                    text = "CORE BODY AUGMENTATIONS",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                // 1. Max Health Augment
                val hpLvl = profile?.maxHealthLevel ?: 1
                StatUpgradeRow(
                    title = "NANOTECH SHIELD CELL (HP)",
                    desc = "Increases player limit health barrier (+20 HP)",
                    level = hpLvl,
                    cost = getUpgradeCost(hpLvl),
                    canAfford = coins >= getUpgradeCost(hpLvl),
                    isMaxed = hpLvl >= 5,
                    onBuy = { onPurchaseUpgrade("HP") }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 2. Kinetic Damage Augment
                val dmgLvl = profile?.damageLevel ?: 1
                StatUpgradeRow(
                    title = "KINETIC AMMUNITION CALIBRATION (DMG)",
                    desc = "Supercharges player weapon rounds impact force (+25%)",
                    level = dmgLvl,
                    cost = getUpgradeCost(dmgLvl),
                    canAfford = coins >= getUpgradeCost(dmgLvl),
                    isMaxed = dmgLvl >= 5,
                    onBuy = { onPurchaseUpgrade("DMG") }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 3. Slow motion Augment
                val slowMoLvl = profile?.slowMoLevel ?: 1
                StatUpgradeRow(
                    title = "NEURAL TIME-DILATION COPROCESSOR (SLO-MO)",
                    desc = "Enhances neuro-processor recovery speed and capacity (+20%)",
                    level = slowMoLvl,
                    cost = getUpgradeCost(slowMoLvl),
                    canAfford = coins >= getUpgradeCost(slowMoLvl),
                    isMaxed = slowMoLvl >= 5,
                    onBuy = { onPurchaseUpgrade("SLOM") }
                )
            }

            // Section 2: Weapons Armory Lockers
            item {
                Text(
                    text = "WEAPONS INVENTORY LOCKER",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                val unlockedGunsList = profile?.unlockedGuns?.split(",") ?: listOf("PISTOL")
                val equippedGun = profile?.equippedGun ?: "PISTOL"

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Render list of guns
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(GunType.values()) { gun ->
                            val isUnlocked = unlockedGunsList.contains(gun.name)
                            val isEquipped = equippedGun == gun.name

                            CyberWeaponCard(
                                gun = gun,
                                isUnlocked = isUnlocked,
                                isEquipped = isEquipped,
                                canAfford = coins >= gun.baseCost,
                                onAction = {
                                    if (isUnlocked) {
                                        onEquipGun(gun)
                                    } else {
                                        onUnlockGun(gun)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Section 3: Holographic Weapon Skins Customizer
            item {
                Text(
                    text = "HOLOGRAPHIC CHASSIS SKINS",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                val unlockedSkinsList = profile?.unlockedSkins?.split(",") ?: listOf("CARBON")
                val equippedSkin = profile?.equippedSkin ?: "CARBON"

                Row(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(SkinType.values()) { skin ->
                            val isUnlocked = unlockedSkinsList.contains(skin.name)
                            val isEquipped = equippedSkin == skin.name

                            CyberSkinCard(
                                skin = skin,
                                isUnlocked = isUnlocked,
                                isEquipped = isEquipped,
                                canAfford = coins >= skin.cost,
                                onAction = {
                                    if (isUnlocked) {
                                        onEquipSkin(skin)
                                    } else {
                                        onUnlockSkin(skin)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

fun getUpgradeCost(level: Int): Int {
    return when (level) {
        1 -> 50
        2 -> 120
        3 -> 250
        4 -> 450
        else -> 9999
    }
}

@Composable
fun StatUpgradeRow(
    title: String,
    desc: String,
    level: Int,
    cost: Int,
    canAfford: Boolean,
    isMaxed: Boolean,
    onBuy: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0x3300FFCC), RoundedCornerShape(8.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0E17))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = desc,
                    color = Color.Gray,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                // Visual tier blocks
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 1..5) {
                        val active = i <= level
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(1f.dp))
                                .background(if (active) Color(0xFF00FFCC) else Color(0x22FFFFFF))
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LVL $level/5",
                        color = Color(0xFF00FFCC),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (isMaxed) {
                Text(
                    text = "MAXED",
                    color = Color(0xFF39FF14),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color(0x1F39FF14))
                        .border(1.dp, Color(0xFF39FF14), RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            } else {
                Button(
                    onClick = onBuy,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF005342),
                        disabledContainerColor = Color(0xFF1E1E24)
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("upgrade_${title.split(" ").last().lowercase()}_btn"),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text(
                        text = "$cost CR",
                        color = if (canAfford) Color(0xFF00FFCC) else Color.Gray,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun CyberWeaponCard(
    gun: GunType,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(170.dp)
            .height(230.dp)
            .border(
                width = 1.dp,
                color = when {
                    isEquipped -> Color(0xFFFFCC00)
                    isUnlocked -> Color(0xFF00FFFF)
                    else -> Color(0x22FFFFFF)
                },
                shape = RoundedCornerShape(10.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0A11))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // Header badge or status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEquipped) "READY" else if (isUnlocked) "UNLOCKED" else "LOCKED",
                        color = if (isEquipped) Color(0xFFFFCC00) else if (isUnlocked) Color(0xFF00FFFF) else Color.DarkGray,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(gun.bulletColor, RoundedCornerShape(5.dp))
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = gun.displayName,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Gun specific stats descriptors
                StatBlockMini("DMG", gun.damage.toInt().toString())
                StatBlockMini("ROF", "${1000 / gun.fireRateMs} rounds/s")
                StatBlockMini("CLIP", "${gun.maxAmmo} cap")
            }

            Button(
                onClick = onAction,
                enabled = isUnlocked || canAfford,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .testTag("weapon_action_${gun.name.lowercase()}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isEquipped -> Color(0x33FFCC00)
                        isUnlocked -> Color(0x3300FFFF)
                        else -> Color(0xFFFF0055)
                    },
                    disabledContainerColor = Color(0x11FFFFFF)
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = when {
                        isEquipped -> "EQUIPPED"
                        isUnlocked -> "EQUIP"
                        else -> "UNLOCK ${gun.baseCost}CR"
                    },
                    color = when {
                        isEquipped -> Color(0xFFFFCC00)
                        isUnlocked -> Color(0xFF00FFFF)
                        canAfford -> Color.White
                        else -> Color.DarkGray
                    },
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun StatBlockMini(label: String, valStr: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        Text(text = valStr, color = Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun CyberSkinCard(
    skin: SkinType,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(130.dp)
            .height(130.dp)
            .border(
                width = 1.dp,
                color = if (isEquipped) skin.accentColor else Color(0x22FFFFFF),
                shape = RoundedCornerShape(8.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0A11))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = skin.displayName,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Small preview block
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(skin.primaryColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(skin.accentColor)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (isEquipped) skin.accentColor.copy(alpha = 0.15f)
                        else if (isUnlocked) Color(0x1A00FFFF)
                        else Color(0x33FF0055)
                    )
                    .clickable(enabled = isUnlocked || canAfford, onClick = onAction)
                    .testTag("skin_action_${skin.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        isEquipped -> "EQUIPPED"
                        isUnlocked -> "EQUIP"
                        else -> "UNLOCK ${skin.cost} CR"
                    },
                    color = when {
                        isEquipped -> skin.accentColor
                        isUnlocked -> Color(0xFF00FFFF)
                        canAfford -> Color(0xFFFF5555)
                        else -> Color.DarkGray
                    },
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
