package com.denberg28.buildmaker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.buildmaker.model.AccountSaveStore
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.HeroSave
import com.denberg28.buildmaker.ui.components.CharacterArtRenderer.drawCampfireHeroScene
import com.denberg28.buildmaker.ui.theme.GothicColors
import com.denberg28.buildmaker.ui.theme.GothicSpacing
import kotlinx.coroutines.delay

// UI — Widescreen Landscape Diablo II Campfire Title & Character Roster Screen
@Composable
fun TitleAndCharacterScreen(
    account: AccountSaveStore,
    exportedJsonPreview: String?,
    onCreateHero: (String, HeroClass, Boolean) -> Unit,
    onSelectHero: (String) -> Unit,
    onDeleteHero: (String) -> Unit,
    onExportHero: (String) -> Unit,
    onImportHeroJson: (String) -> Unit,
    onDismissExport: () -> Unit
) {
    var showCreateOverlay by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var highlightedHeroId by remember(account.characters) {
        mutableStateOf(account.characters.firstOrNull()?.id)
    }
    var campfireTime by remember { mutableDoubleStateOf(0.0) }

    LaunchedEffect(Unit) {
        while (true) {
            campfireTime += 0.05
            delay(50L)
        }
    }

    val previewHero = account.characters.firstOrNull { it.id == highlightedHeroId }
    val previewClass = previewHero?.heroClass ?: HeroClass.PALADIN

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF1A0A09), GothicColors.ObsidianBg, Color(0xFF120C0E))
                )
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // LEFT PANE: Live Animated Campfire Hero Showcase
            Surface(
                color = Color(0xFF0C090D),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, GothicColors.BorderGold),
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCampfireHeroScene(previewClass, campfireTime)
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "ASHEN SANCTUARY",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp, letterSpacing = 2.5.sp),
                            color = GothicColors.AccentGold
                        )
                        Text(
                            text = "Mobile Diablo II Action RPG",
                            style = MaterialTheme.typography.bodySmall,
                            color = GothicColors.MutedText
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Color(0xAA0A080C))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = previewHero?.let { "${it.name} — Lv ${it.level} ${it.heroClass.displayName}" }
                                ?: "${previewClass.displayName} — ${previewClass.title}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(previewClass.primaryColorHex)
                        )
                        Text(
                            text = previewClass.loreSummary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2
                        )
                    }
                }
            }

            // RIGHT PANE: Character Roster & Actions
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showCreateOverlay = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = GothicColors.LifeCrimson, contentColor = Color.White)
                    ) {
                        Text("+ Create New Hero", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        border = BorderStroke(1.dp, GothicColors.BorderGold)
                    ) {
                        Text("Import JSON", color = GothicColors.AccentGold, fontSize = 12.sp)
                    }
                }

                Surface(
                    color = GothicColors.PanelDark,
                    shape = RoundedCornerShape(GothicSpacing.CornerRadius),
                    border = BorderStroke(1.dp, GothicColors.BorderGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Heroes: ${account.characters.size}", style = MaterialTheme.typography.bodySmall)
                        Text("Shared Stash: ${account.sharedStash.size} items", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold)
                    }
                }

                if (account.characters.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("The campfire awaits a champion.", style = MaterialTheme.typography.titleMedium, color = GothicColors.AccentGold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tap '+ Create New Hero' to choose Amazon, Necromancer, Barbarian, Sorceress, or Paladin.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(account.characters, key = { it.id }) { hero ->
                            HeroRosterCard(
                                hero = hero,
                                selected = hero.id == highlightedHeroId,
                                onHighlight = { highlightedHeroId = hero.id },
                                onPlay = { onSelectHero(hero.id) },
                                onExport = { onExportHero(hero.id) },
                                onDelete = { onDeleteHero(hero.id) }
                            )
                        }
                    }
                }
            }
        }

        // Widescreen Landscape Create Hero Overlay (zero clipping on all landscape phones!)
        if (showCreateOverlay) {
            CreateHeroLandscapeOverlay(
                campfireTime = campfireTime,
                onDismiss = { showCreateOverlay = false },
                onConfirm = { name, cls, hc ->
                    showCreateOverlay = false
                    onCreateHero(name, cls, hc)
                }
            )
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = GothicColors.PanelDark,
            title = { Text("Import Hero Build JSON", color = GothicColors.AccentGold) },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Paste HeroSave JSON") },
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    showImportDialog = false
                    onImportHeroJson(jsonInput)
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (exportedJsonPreview != null) {
        AlertDialog(
            onDismissRequest = onDismissExport,
            containerColor = GothicColors.PanelDark,
            title = { Text("Hero Build JSON Backup", color = GothicColors.AccentGold) },
            text = {
                OutlinedTextField(
                    value = exportedJsonPreview,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().height(140.dp)
                )
            },
            confirmButton = {
                Button(onClick = onDismissExport) { Text("Close") }
            }
        )
    }
}

@Composable
private fun HeroRosterCard(
    hero: HeroSave,
    selected: Boolean,
    onHighlight: () -> Unit,
    onPlay: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val classColor = Color(hero.heroClass.primaryColorHex)
    val deadHardcore = hero.hardcore && !hero.alive

    Surface(
        color = if (selected) GothicColors.PanelElevated else GothicColors.PanelDark,
        shape = RoundedCornerShape(GothicSpacing.CornerRadius),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (deadHardcore) Color(0xFF4B5563) else if (selected) GothicColors.AccentGold else GothicColors.BorderGold.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onHighlight() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = hero.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (deadHardcore) Color(0xFF9CA3AF) else if (hero.hardcore) GothicColors.LifeBright else GothicColors.AccentGold
                    )
                    if (hero.hardcore) {
                        Text(
                            text = if (deadHardcore) "FALLEN HC" else "HC",
                            style = MaterialTheme.typography.labelMedium,
                            color = GothicColors.LifeBright
                        )
                    }
                }
                Text(
                    text = "Lv ${hero.level} ${hero.heroClass.displayName} • ${hero.difficulty.displayName} • ${hero.gold}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = classColor
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!deadHardcore) {
                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = GothicColors.AccentGold, contentColor = Color.Black)
                    ) { Text("Play", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
                OutlinedButton(onClick = onExport, border = BorderStroke(1.dp, GothicColors.BorderGold)) {
                    Text("JSON", color = GothicColors.ParchmentText, fontSize = 11.sp)
                }
                TextButton(onClick = onDelete) {
                    Text("Del", color = GothicColors.LifeBright, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun CreateHeroLandscapeOverlay(
    campfireTime: Double,
    onDismiss: () -> Unit,
    onConfirm: (String, HeroClass, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf(HeroClass.PALADIN) }
    var hardcore by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD060508))
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = GothicColors.PanelDark,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, GothicColors.AccentGold),
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left: Live Campfire Preview of Chosen Class
                Box(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, GothicColors.BorderGold, RoundedCornerShape(8.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCampfireHeroScene(selectedClass, campfireTime)
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Color(0xBB0A080C))
                            .padding(8.dp)
                    ) {
                        Text("${selectedClass.displayName} — ${selectedClass.title}", style = MaterialTheme.typography.titleSmall, color = Color(selectedClass.primaryColorHex))
                        Text(selectedClass.loreSummary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "STR ${selectedClass.baseStr}  DEX ${selectedClass.baseDex}  VIT ${selectedClass.baseVit}  ENE ${selectedClass.baseEne}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GothicColors.AccentGold
                        )
                    }
                }

                // Right: Class Selector, Name & Hardcore Controls (scrollable)
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Create Your Champion", style = MaterialTheme.typography.titleMedium, color = GothicColors.AccentGold)
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(20) },
                        label = { Text("Hero Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        HeroClass.entries.forEach { cls ->
                            val active = cls == selectedClass
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) Color(0xFF2D2330) else GothicColors.PanelElevated)
                                    .border(if (active) 1.5.dp else 1.dp, if (active) Color(cls.primaryColorHex) else Color(0xFF332D38), RoundedCornerShape(6.dp))
                                    .clickable { selectedClass = cls }
                                    .padding(vertical = 8.dp, horizontal = 2.dp)
                            ) {
                                Text(
                                    text = cls.displayName.take(5),
                                    color = Color(cls.primaryColorHex),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hardcore, onCheckedChange = { hardcore = it })
                        Spacer(Modifier.width(4.dp))
                        Text("Hardcore Mode (Permanent Death)", color = GothicColors.LifeBright, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.weight(1f))

                    Button(
                        onClick = { onConfirm(name.ifBlank { selectedClass.displayName }, selectedClass, hardcore) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GothicColors.LifeCrimson, contentColor = Color.White)
                    ) {
                        Text("ENTER SANCTUARY", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
