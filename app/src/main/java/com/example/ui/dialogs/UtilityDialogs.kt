package com.example.ui.dialogs

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RegulationRuleset
import com.example.model.SavedTeam
import com.example.ui.theme.*

@Composable
fun ShowdownImportExportDialog(
    currentExportText: String,
    onDismiss: () -> Unit,
    onImport: (String) -> Boolean
) {
    val colors = PokeMetaTheme.colors
    var pasteText by remember(currentExportText) { mutableStateOf(currentExportText) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            kotlinx.coroutines.delay(1800)
            copiedFeedback = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Poképaste", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pasteText,
                    onValueChange = {
                        pasteText = it
                        importError = null
                    },
                    shape = BentoSubCardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    textStyle = MonoSmallStyle.copy(color = colors.textPrimary, fontSize = 11.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.textPrimary,
                        unfocusedBorderColor = colors.hairline,
                        focusedContainerColor = colors.surfaceSubtle,
                        unfocusedContainerColor = colors.surfaceSubtle
                    )
                )
                if (importError != null) {
                    Text(importError!!, style = MaterialTheme.typography.bodySmall, color = colors.critical)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            val toCopy = pasteText.ifBlank { currentExportText }
                            if (toCopy.isNotBlank()) {
                                clipboard.setText(AnnotatedString(toCopy))
                                copiedFeedback = true
                            }
                        },
                        shape = UberButtonShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (copiedFeedback) colors.electricGreenSoft else colors.surfaceMuted,
                            contentColor = if (copiedFeedback) colors.electricGreenOnSoft else colors.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (copiedFeedback) "Copié !" else "Copier", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    FilledTonalButton(
                        onClick = {
                            pasteText = ""
                            importError = null
                        },
                        shape = UberButtonShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.surfaceMuted,
                            contentColor = colors.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Effacer", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pasteText.isBlank()) {
                        importError = "Collez un Poképaste valide avant d'importer."
                    } else if (onImport(pasteText)) {
                        onDismiss()
                    } else {
                        importError = "Format Showdown non reconnu."
                    }
                },
                shape = UberButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.buttonPrimaryBg,
                    contentColor = colors.buttonPrimaryFg
                )
            ) {
                Text("Importer", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = colors.textSecondary) }
        }
    )
}

@Composable
fun ShareTeamDialog(
    shareLink: String,
    pokepaste: String,
    onDismiss: () -> Unit,
    onImportLink: (String) -> Boolean
) {
    val colors = PokeMetaTheme.colors
    var inputCode by remember { mutableStateOf("") }
    var linkCopied by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LaunchedEffect(linkCopied) {
        if (linkCopied) {
            kotlinx.coroutines.delay(1800)
            linkCopied = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Partager l'équipe", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Lien d'équipe", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textSecondary)
                Surface(
                    shape = BentoSubCardShape,
                    color = colors.surfaceSubtle
                ) {
                    Text(
                        text = shareLink,
                        style = MonoSmallStyle,
                        color = colors.textPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(shareLink))
                            linkCopied = true
                        },
                        shape = UberButtonShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (linkCopied) colors.electricGreenSoft else colors.surfaceMuted,
                            contentColor = if (linkCopied) colors.electricGreenOnSoft else colors.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (linkCopied) "Copié !" else "Copier", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Button(
                        onClick = {
                            runCatching {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "$shareLink\n\n$pokepaste")
                                }
                                context.startActivity(Intent.createChooser(send, "Partager l'équipe PokéMeta"))
                            }
                        },
                        shape = UberButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.buttonPrimaryBg,
                            contentColor = colors.buttonPrimaryFg
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Envoyer", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                HorizontalDivider(color = colors.hairline)

                Text("Importer un lien", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textSecondary)
                OutlinedTextField(
                    value = inputCode,
                    onValueChange = {
                        inputCode = it
                        importError = null
                    },
                    placeholder = { Text("Coller le code d'équipe…", color = colors.textMuted) },
                    shape = PillShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.textPrimary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = colors.surfaceMuted,
                        unfocusedContainerColor = colors.surfaceMuted,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                if (importError != null) {
                    Text(importError!!, style = MaterialTheme.typography.bodySmall, color = colors.critical)
                }
            }
        },
        confirmButton = {
            if (inputCode.isNotBlank()) {
                Button(
                    onClick = {
                        if (onImportLink(inputCode)) {
                            onDismiss()
                        } else {
                            importError = "Code d'équipe invalide ou corrompu."
                        }
                    },
                    shape = UberButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.buttonPrimaryBg,
                        contentColor = colors.buttonPrimaryFg
                    )
                ) { Text("Charger", fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = colors.textSecondary) }
        }
    )
}

@Composable
fun SaveTeamDialog(
    initialName: String,
    canOverwriteExisting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var name by remember(initialName) { mutableStateOf(initialName) }
    var saveAsCopy by remember(canOverwriteExisting) { mutableStateOf(!canOverwriteExisting) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Sauvegarder l'équipe", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom de l'équipe") },
                    shape = BentoSubCardShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.textPrimary,
                        unfocusedBorderColor = colors.hairline,
                        focusedContainerColor = colors.surfaceSubtle,
                        unfocusedContainerColor = colors.surfaceSubtle,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                if (canOverwriteExisting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Enregistrer comme nouvelle copie",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                        Switch(
                            checked = saveAsCopy,
                            onCheckedChange = { saveAsCopy = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.electricGreen
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(trimmed, saveAsCopy)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                shape = UberButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.buttonPrimaryBg,
                    contentColor = colors.buttonPrimaryFg,
                    disabledContainerColor = colors.surfaceMuted,
                    disabledContentColor = colors.textMuted
                )
            ) { Text(if (saveAsCopy) "Enregistrer copie" else "Sauvegarder", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = colors.textSecondary) }
        }
    )
}

@Composable
fun SavedTeamsListDialog(
    teams: List<SavedTeam>,
    activeTeamId: String,
    onDismiss: () -> Unit,
    onSelect: (SavedTeam) -> Unit,
    onDuplicate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var renamingTeam by remember { mutableStateOf<SavedTeam?>(null) }
    var renameText by remember { mutableStateOf("") }
    var confirmDeleteTeam by remember { mutableStateOf<SavedTeam?>(null) }

    val filtered = remember(teams, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) teams else teams.filter {
            it.name.lowercase().contains(q) ||
                it.archetypeTag.lowercase().contains(q) ||
                it.regulationId.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Mes équipes (${teams.size})", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filtrer mes équipes…", color = colors.textMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.textPrimary) },
                    singleLine = true,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.textPrimary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = colors.surfaceMuted,
                        unfocusedContainerColor = colors.surfaceMuted,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { team ->
                        val isActive = team.id == activeTeamId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BentoSubCardShape)
                                .clickable { onSelect(team); onDismiss() },
                            shape = BentoSubCardShape,
                            color = if (isActive) colors.electricGreenSoft else colors.surfaceSubtle
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = team.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isActive) colors.electricGreenOnSoft else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${team.archetypeTag} · ${team.members.size} Pokémon · ${team.regulationId.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onDuplicate(team.id) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Dupliquer",
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (!team.id.startsWith("preset_")) {
                                        IconButton(
                                            onClick = {
                                                renamingTeam = team
                                                renameText = team.name
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Renommer",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { confirmDeleteTeam = team },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Supprimer",
                                                tint = colors.critical,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = colors.textPrimary, fontWeight = FontWeight.SemiBold) }
        }
    )

    renamingTeam?.let { t ->
        AlertDialog(
            onDismissRequest = { renamingTeam = null },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = { Text("Renommer l'équipe", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    shape = BentoSubCardShape,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameText.trim()
                        if (trimmed.isNotEmpty()) {
                            onRename(t.id, trimmed)
                            renamingTeam = null
                        }
                    },
                    enabled = renameText.isNotBlank(),
                    shape = UberButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.buttonPrimaryBg,
                        contentColor = colors.buttonPrimaryFg
                    )
                ) { Text("Valider", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renamingTeam = null }) { Text("Annuler", color = colors.textSecondary) }
            }
        )
    }

    confirmDeleteTeam?.let { t ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTeam = null },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = { Text("Supprimer « ${t.name} » ?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
            text = { Text("Cette action est irréversible.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(t.id)
                        confirmDeleteTeam = null
                    },
                    shape = UberButtonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical, contentColor = Color.White)
                ) { Text("Supprimer", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTeam = null }) { Text("Annuler", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
fun CustomRulesetDialog(
    currentCustom: RegulationRuleset,
    onDismiss: () -> Unit,
    onApply: (RegulationRuleset) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var maxRestricted by remember(currentCustom) { mutableIntStateOf(currentCustom.maxRestricted) }
    var allowMega by remember(currentCustom) { mutableStateOf(currentCustom.allowMega) }
    var allowTera by remember(currentCustom) { mutableStateOf(currentCustom.allowTera) }
    var allowParadox by remember(currentCustom) { mutableStateOf(currentCustom.allowParadox) }
    var allowSubLeg by remember(currentCustom) { mutableStateOf(currentCustom.allowSubLegendaries) }
    var itemClause by remember(currentCustom) { mutableStateOf(currentCustom.itemClause) }
    var useStatPoints by remember(currentCustom) { mutableStateOf(currentCustom.useStatPoints) }
    var level50 by remember(currentCustom) { mutableStateOf(currentCustom.defaultLevel == 50) }
    var jsonText by remember(currentCustom) { mutableStateOf(currentCustom.toJsonString()) }
    var jsonError by remember { mutableStateOf<String?>(null) }

    fun syncJsonFromToggles() {
        val updated = currentCustom.copy(
            maxRestricted = maxRestricted,
            allowMega = allowMega,
            allowTera = allowTera,
            allowParadox = allowParadox,
            allowSubLegendaries = allowSubLeg,
            itemClause = itemClause,
            useStatPoints = useStatPoints,
            defaultLevel = if (level50) 50 else 100
        )
        jsonText = updated.toJsonString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Format personnalisé", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Restreints max : $maxRestricted", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(0, 1, 2, 6).forEach { q ->
                            val sel = maxRestricted == q
                            Surface(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .clickable { maxRestricted = q; syncJsonFromToggles() },
                                shape = PillShape,
                                color = if (sel) colors.buttonPrimaryBg else colors.surfaceMuted
                            ) {
                                Text(
                                    text = "$q",
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = if (sel) colors.buttonPrimaryFg else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                RuleToggleRow("Points de Stats Champions (66 SP)", useStatPoints) { useStatPoints = it; syncJsonFromToggles() }
                RuleToggleRow("Méga-Évolutions autorisées", allowMega) { allowMega = it; syncJsonFromToggles() }
                RuleToggleRow("Téracristallisation active", allowTera) { allowTera = it; syncJsonFromToggles() }
                RuleToggleRow("Paradoxes autorisés", allowParadox) { allowParadox = it; syncJsonFromToggles() }
                RuleToggleRow("Sous-Légendaires autorisés", allowSubLeg) { allowSubLeg = it; syncJsonFromToggles() }
                RuleToggleRow("Item Clause (objets uniques)", itemClause) { itemClause = it; syncJsonFromToggles() }
                RuleToggleRow("Niveau 50 (sinon Nv. 100)", level50) { level50 = it; syncJsonFromToggles() }

                Text("JSON", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textSecondary)
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it; jsonError = null },
                    shape = BentoSubCardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    textStyle = MonoSmallStyle.copy(color = colors.textPrimary, fontSize = 10.sp)
                )
                if (jsonError != null) {
                    Text(jsonError!!, style = MaterialTheme.typography.bodySmall, color = colors.critical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = RegulationRuleset.fromJsonString(jsonText, currentCustom)
                    if (parsed != null) {
                        onApply(parsed)
                        onDismiss()
                    } else {
                        jsonError = "JSON invalide. Vérifiez la syntaxe."
                    }
                },
                shape = UberButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.buttonPrimaryBg,
                    contentColor = colors.buttonPrimaryFg
                )
            ) { Text("Appliquer", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = colors.textSecondary) }
        }
    )
}

@Composable
private fun RuleToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = PokeMetaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.electricGreen
            )
        )
    }
}
