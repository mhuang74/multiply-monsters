package com.mhuang.multiplymonsters.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhuang.multiplymonsters.R
import com.mhuang.multiplymonsters.domain.Catalog
import com.mhuang.multiplymonsters.domain.FactProgress
import com.mhuang.multiplymonsters.domain.LearningEngine
import com.mhuang.multiplymonsters.domain.RaceRules
import com.mhuang.multiplymonsters.domain.Stage
import com.mhuang.multiplymonsters.ui.components.CreatureArt
import com.mhuang.multiplymonsters.ui.components.CreatureBubble
import com.mhuang.multiplymonsters.ui.components.GhostArt
import com.mhuang.multiplymonsters.ui.theme.Cream
import com.mhuang.multiplymonsters.ui.theme.Ink
import com.mhuang.multiplymonsters.ui.theme.InkSoft
import com.mhuang.multiplymonsters.ui.theme.Orange
import com.mhuang.multiplymonsters.ui.theme.OrangeSoft
import com.mhuang.multiplymonsters.ui.theme.Purple
import com.mhuang.multiplymonsters.ui.theme.PurpleSoft
import com.mhuang.multiplymonsters.ui.theme.Teal
import com.mhuang.multiplymonsters.ui.theme.TealSoft

@Composable
fun HomeScreen(vm: MainViewModel, progress: Map<Int, FactProgress>) {
    val now = System.currentTimeMillis()
    val statuses = remember(progress, now) {
        LearningEngine({ now }).creatureStatuses(progress, now)
    }
    val hungryCount = statuses.count { it.hungry }
    val discovered = statuses.count { it.discovered }
    val hero = statuses.firstOrNull { it.hungry }
        ?: statuses.firstOrNull { it.discovered }
        ?: statuses.first()
    val heroStage = if (hero.discovered) hero.stage else Stage.EGG
    val level3 = RaceRules.level3Count(progress)
    val raceUnlocked = RaceRules.isUnlocked(progress)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cream, Color(0xFFF1ECFF)))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                text = bilingual(R.string.home_title, R.string.home_title_zh),
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Purple,
            )
            Text(
                text = bilingual(R.string.home_subtitle, R.string.home_subtitle_zh),
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
                color = InkSoft,
            )

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatChip(
                    text = if (hungryCount > 0) {
                        bilingual(R.string.home_hungry, R.string.home_hungry_zh, hungryCount)
                    } else {
                        bilingual(R.string.home_hungry_none, R.string.home_hungry_none_zh)
                    },
                    background = OrangeSoft,
                    contentColor = Color(0xFF8A5300),
                )
                StatChip(
                    text = bilingual(
                        R.string.home_collection_subtitle,
                        R.string.home_collection_subtitle_zh,
                        discovered,
                        Catalog.CREATURE_COUNT,
                    ),
                    background = TealSoft,
                    contentColor = Color(0xFF0E6B57),
                )
            }

            Spacer(Modifier.height(14.dp))

            // Hero: Creature Time
            Surface(
                onClick = { vm.startSession() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.15f),
                shape = RoundedCornerShape(32.dp),
                color = Purple,
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bilingual(R.string.home_creature_title, R.string.home_creature_title_zh),
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = bilingual(
                                R.string.home_creature_subtitle,
                                R.string.home_creature_subtitle_zh,
                            ),
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .background(Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(12.dp),
                    ) {
                        CreatureBubble(
                            creatureId = hero.creature.id,
                            stage = heroStage,
                            feedbackTick = 0,
                            lastCorrect = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.95f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Collection
                Surface(
                    onClick = { vm.openCollection() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    shape = RoundedCornerShape(28.dp),
                    color = Teal,
                    shadowElevation = 5.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(Modifier.size(64.dp)) {
                            CreatureArt(
                                creatureId = hero.creature.id,
                                stage = if (discovered > 0) heroStage else Stage.EGG,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column {
                            Text(
                                text = bilingual(R.string.home_collection_title, R.string.home_collection_title_zh),
                                fontSize = 20.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            Text(
                                text = bilingual(
                                    R.string.home_collection_subtitle,
                                    R.string.home_collection_subtitle_zh,
                                    discovered,
                                    Catalog.CREATURE_COUNT,
                                ),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                }

                // Ghost Race
                Surface(
                    onClick = { if (raceUnlocked) vm.openRace() },
                    enabled = raceUnlocked,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    shape = RoundedCornerShape(28.dp),
                    color = if (raceUnlocked) Orange else Color(0xFFE2DDF5),
                    shadowElevation = 5.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(Color.White.copy(alpha = 0.25f), CircleShape)
                                .padding(8.dp),
                        ) {
                            GhostArt(modifier = Modifier.fillMaxSize())
                        }
                        Column {
                            Text(
                                text = bilingual(R.string.home_race_title, R.string.home_race_title_zh),
                                fontSize = 20.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (raceUnlocked) Ink else Ink.copy(alpha = 0.55f),
                            )
                            Text(
                                text = if (raceUnlocked) {
                                    bilingual(R.string.home_race_unlocked, R.string.home_race_unlocked_zh)
                                } else {
                                    bilingual(R.string.home_race_locked, R.string.home_race_locked_zh, level3)
                                },
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (raceUnlocked) Ink.copy(alpha = 0.75f) else Ink.copy(alpha = 0.55f),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                onClick = { vm.openParent() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                contentColor = InkSoft,
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = bilingual(R.string.home_parent, R.string.home_parent_zh),
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkSoft,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(text: String, background: Color, contentColor: Color) {
    Surface(shape = RoundedCornerShape(50), color = background) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
        )
    }
}
