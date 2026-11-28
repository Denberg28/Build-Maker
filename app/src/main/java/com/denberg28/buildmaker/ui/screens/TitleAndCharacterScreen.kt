package com.denberg28.buildmaker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denberg28.buildmaker.model.AccountSaveStore
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.HeroSave
import com.denberg28.buildmaker.ui.theme.GothicColors
import com.denberg28.buildmaker.ui.theme.GothicSpacing

// UI — Diablo II Campfire Title & Character Selection Screen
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
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A0B0B), GothicColors.ObsidianBg, Color(0xFF140D09))
                )
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Gothic Title Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ASHEN SANCTUARY",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, letterSpacing = 3.sp),
                    color = GothicColors.AccentGold
                )
                Text(
                    text = "Gothic Action RPG • 5 Classes • 5 Acts • Runewords • Horadric Cube",
                    style = MaterialTheme.typography.bodySmall,
                    color = GothicColors.MutedText
                )
            }

            Spacer(Modifier.height(14.dp))

            // Primary Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = GothicColors.LifeCrimson, contentColor = Color.White)
                ) {
                    Text("+ Create New Hero", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showImportDialog = true },
                    border = BorderStroke(1.dp, GothicColors.BorderGold)
                ) {
                    Text("Import Build JSON", color = GothicColors.AccentGold)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Shared Stash Summary
            Surface(
                color = GothicColors.PanelDark,
                shape = RoundedCornerShape(GothicSpacing.CornerRadius),
                border = BorderStroke(1.dp, GothicColors.BorderGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Account Roster: ${account.characters.size} Hero(es)", style = MaterialTheme.typography.bodySmall)
                    Text("Shared Stash: ${account.sharedStash.size} Item(s)", style = MaterialTheme.typography.bodySmall, color = GothicColors.AccentGold)
                }
            }

            Spacer(Modifier.height(10.dp))

            if (account.characters.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("The campfire awaits a champion.", style = MaterialTheme.typography.titleMedium, color = GothicColors.AccentGold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Tap '+ Create New Hero' to choose Amazon, Necromancer, Barbarian, Sorceress, or Paladin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GothicColors.MutedText
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(account.characters, key = { it.id }) { hero ->
                        HeroRosterCard(
                            hero = hero,
                            onPlay = { onSelectHero(hero.id) },
                            onExport = { onExportHero(hero.id) },
                            onDelete = { onDeleteHero(hero.id) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateHeroDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, cls, hc ->
                showCreateDialog = false
                onCreateHero(name, cls, hc)
            }
        )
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
                    modifier = Modifier.fillMaxWidth().height(160.dp)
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
                    modifier = Modifier.fillMaxWidth().height(200.dp)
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
    onPlay: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val classColor = Color(hero.heroClass.primaryColorHex)
    val deadHardcore = hero.hardcore && !hero.alive

    Surface(
        color = GothicColors.PanelDark,
        shape = RoundedCornerShape(GothicSpacing.CornerRadius),
        border = BorderStroke(1.dp, if (deadHardcore) Color(0xFF4B5563) else GothicColors.BorderGold),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !deadHardcore) { onPlay() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = hero.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (deadHardcore) Color(0xFF9CA3AF) else if (hero.hardcore) GothicColors.LifeBright else GothicColors.AccentGold
                    )
                    if (hero.hardcore) {
                        Text(
                            text = if (deadHardcore) "FALLEN HC" else "HARDCORE",
                            style = MaterialTheme.typography.labelMedium,
                            color = GothicColors.LifeBright
                        )
                    }
                }
                Text(
                    text = "Lv ${hero.level} ${hero.heroClass.displayName} • ${hero.difficulty.displayName} • ${hero.gold} Gold",
                    style = MaterialTheme.typography.bodySmall,
                    color = classColor
                )
                Text(
                    text = "Kills: ${hero.killsTotal} • Bosses: ${hero.bossesKilled.size} • Waypoints: ${hero.unlockedWaypoints.size}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!deadHardcore) {
                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = GothicColors.AccentGold, contentColor = Color.Black)
                    ) { Text("Play") }
                }
                OutlinedButton(onClick = onExport, border = BorderStroke(1.dp, GothicColors.BorderGold)) {
                    Text("JSON", color = GothicColors.ParchmentText)
                }
                TextButton(onClick = onDelete) {
                    Text("Del", color = GothicColors.LifeBright)
                }
            }
        }
    }
}

@Composable
private fun CreateHeroDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, HeroClass, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf(HeroClass.PALADIN) }
    var hardcore by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GothicColors.PanelDark,
        title = { Text("Create Hero", color = GothicColors.AccentGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(20) },
                    label = { Text("Hero Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Select Class:", style = MaterialTheme.typography.titleSmall, color = GothicColors.AccentGold)
                HeroClass.entries.forEach { cls ->
                    val active = cls == selectedClass
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) GothicColors.AccentGold else Color(0xFF332D38),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .background(if (active) Color(0xFF28202B) else Color.Transparent, RoundedCornerShape(6.dp))
                            .clickable { selectedClass = cls }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${cls.displayName} — ${cls.title}", style = MaterialTheme.typography.titleSmall, color = Color(cls.primaryColorHex))
                            Text(cls.loreSummary, style = MaterialTheme.typography.bodySmall)
                            Text("STR ${cls.baseStr} | DEX ${cls.baseDex} | VIT ${cls.baseVit} | ENE ${cls.baseEne}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hardcore, onCheckedChange = { hardcore = it })
                    Spacer(Modifier.width(4.dp))
                    Text("Hardcore Mode (Permanent Death!)", color = GothicColors.LifeBright, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.ifBlank { selectedClass.displayName }, selectedClass, hardcore) },
                colors = ButtonDefaults.buttonColors(containerColor = GothicColors.LifeCrimson, contentColor = Color.White)
            ) { Text("Enter Sanctuary") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
