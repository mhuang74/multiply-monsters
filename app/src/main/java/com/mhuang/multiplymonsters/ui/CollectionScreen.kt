package com.mhuang.multiplymonsters.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mhuang.multiplymonsters.R
import com.mhuang.multiplymonsters.domain.Catalog
import com.mhuang.multiplymonsters.domain.CreatureStatus
import com.mhuang.multiplymonsters.domain.FactProgress
import com.mhuang.multiplymonsters.domain.LearningEngine
import com.mhuang.multiplymonsters.domain.Stage
import com.mhuang.multiplymonsters.ui.components.CreatureArt
import com.mhuang.multiplymonsters.ui.components.FullWidthButton
import com.mhuang.multiplymonsters.ui.components.RoundIconButton
import com.mhuang.multiplymonsters.ui.components.stageLabel
import com.mhuang.multiplymonsters.ui.theme.Cream
import com.mhuang.multiplymonsters.ui.theme.Ink
import com.mhuang.multiplymonsters.ui.theme.InkSoft
import com.mhuang.multiplymonsters.ui.theme.Orange
import com.mhuang.multiplymonsters.ui.theme.OrangeSoft
import com.mhuang.multiplymonsters.ui.theme.Purple

@Composable
fun CollectionScreen(vm: MainViewModel, progress: Map<Int, FactProgress>) {
    val namesEn = stringArrayResource(R.array.creature_names)
    val namesZh = stringArrayResource(R.array.creature_names_zh)
    fun creatureName(id: Int): String =
        namesEn.getOrElse(id) { "???" } + "\n" + namesZh.getOrElse(id) { "" }
    val now = System.currentTimeMillis()
    val statuses = remember(progress, now) {
        LearningEngine({ now }).creatureStatuses(progress, now)
    }
    val discovered = statuses.count { it.discovered }
    var selected by remember { mutableStateOf<CreatureStatus?>(null) }

    BackHandler { vm.goHome() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .systemBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(label = "←", onClick = { vm.goHome() })
            Column {
                Text(
                    text = bilingual(R.string.collection_title, R.string.collection_title_zh),
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                Text(
                    text = bilingual(
                        R.string.collection_progress,
                        R.string.collection_progress_zh,
                        discovered,
                        Catalog.CREATURE_COUNT,
                    ),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSoft,
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(statuses, key = { it.creature.id }) { status ->
                CreatureCell(
                    status = status,
                    name = if (status.discovered) {
                        creatureName(status.creature.id)
                    } else {
                        stringResource(R.string.creature_unknown)
                    },
                    onClick = { selected = status },
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    selected?.let { status ->
        CreatureDialog(
            status = status,
            name = if (status.discovered) {
                creatureName(status.creature.id)
            } else {
                stringResource(R.string.creature_unknown)
            },
            progress = progress,
            onDismiss = { selected = null },
        )
    }
}

@Composable
private fun CreatureCell(status: CreatureStatus, name: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = if (status.hungry) BorderStroke(2.dp, Orange) else null,
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(76.dp)) {
                CreatureArt(
                    creatureId = status.creature.id,
                    stage = if (status.discovered) status.stage else Stage.EGG,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (status.discovered) 1f else 0.5f),
                )
            }
            Text(
                text = name,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
            if (status.discovered) {
                Text(
                    text = stageLabel(status.stage),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSoft,
                )
            }
            if (status.hungry) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = OrangeSoft,
                ) {
                    Text(
                        text = bilingual(R.string.creature_hungry, R.string.creature_hungry_zh),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF8A5300),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatureDialog(
    status: CreatureStatus,
    name: String,
    progress: Map<Int, FactProgress>,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color.White,
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(150.dp)) {
                    CreatureArt(
                        creatureId = status.creature.id,
                        stage = if (status.discovered) status.stage else Stage.EGG,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (status.discovered) 1f else 0.5f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = name,
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    textAlign = TextAlign.Center,
                )
                if (status.discovered) {
                    Text(
                        text = stageLabel(status.stage),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkSoft,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = bilingual(R.string.collection_facts_title, R.string.collection_facts_title_zh),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkSoft,
                )
                for (factId in status.creature.factIds) {
                    val fact = Catalog.fact(factId)
                    val level = progress[factId]?.level ?: 0
                    Text(
                        text = bilingual(
                            R.string.collection_fact_status,
                            R.string.collection_fact_status_zh,
                            fact.a,
                            fact.b,
                            level,
                        ),
                        modifier = Modifier.padding(vertical = 2.dp),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(16.dp))
                FullWidthButton(
                    text = bilingual(R.string.collection_close, R.string.collection_close_zh),
                    onClick = onDismiss,
                    color = Purple,
                )
            }
        }
    }
}
