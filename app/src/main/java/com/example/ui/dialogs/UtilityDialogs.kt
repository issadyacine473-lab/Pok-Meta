package com.example.ui.dialogs

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RegulationRuleset
import com.example.model.SavedTeam
import com.example.model.TeamLibrary
import com.example.model.isExample
import com.example.ui.screens.TeamAction
import com.example.ui.screens.TeamCard
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun ShowdownImportExportDialog(
    currentExportText: String,
    onDismiss: () -> Unit,
    onImport: (String, (Boolean) -> Unit) -> Unit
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
                    } else {
                        onImport(pasteText) { success ->
                            if (success) onDismiss() else importError = "Format Showdown non reconnu."
                        }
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
    onImportLink: (String, (Boolean) -> Unit) -> Unit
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
                        onImportLink(inputCode) { success ->
                            if (success) onDismiss() else importError = "Code d'équipe invalide ou corrompu."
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
internal fun TeamLibraryPanel(
    library: TeamLibrary,
    state: AnalyzerUiState,
    asTemplate: Boolean,
    onAction: (TeamAction, SavedTeam) -> Unit
) {
    val c = PokeMetaTheme.colors
    var search by rememberSaveable { mutableStateOf("") }
    var byName by rememberSaveable { mutableStateOf(false) }
    val filtered = remember(library, search, byName, asTemplate) {
        library.search(search, byName, includeExamples = asTemplate)
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).imePadding()) {
        Text(if (asTemplate) "Choisir un modèle" else "Mes équipes",
            style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = search, onValueChange = { search = it },
            placeholder = { Text("Équipe ou Pokémon") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true, shape = PillShape,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("team_search")
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${filtered.size} " + if (filtered.size > 1) "équipes" else "équipe",
                Modifier.weight(1f), color = c.textSecondary)
            TextButton(onClick = { byName = !byName }, modifier = Modifier.testTag("team_sort")) {
                Icon(Icons.AutoMirrored.Filled.Sort, "Changer le tri", tint = c.textPrimary)
                Text(if (byName) "Nom A–Z" else "Plus récentes", Modifier.padding(start = 8.dp), color = c.textPrimary)
            }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false),
            contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (filtered.isEmpty()) {
                item {
                    Text(if (search.isBlank()) "Aucune équipe enregistrée." else "Aucun résultat pour cette recherche.",
                        Modifier.padding(vertical = 20.dp), color = c.textSecondary)
                }
            }
            items(filtered, key = { it.id }) { team ->
                if (team.isExample) Text("Exemple", style = MaterialTheme.typography.labelLarge,
                    color = c.textSecondary, modifier = Modifier.padding(bottom = 4.dp))
                TeamCard(team, state, asTemplate = asTemplate, onAction = onAction)
            }
        }
    }
}

@Composable
internal fun TeamEditDialog(
    action: TeamAction, t: SavedTeam, onDismiss: () -> Unit,
    onRename: (String, String) -> Unit, onDelete: (String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var renameText by rememberSaveable(t.id) { mutableStateOf(t.name) }
    if (action == TeamAction.RENAME) {
        AlertDialog(
            onDismissRequest = { onDismiss() },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = { Text("Renommer l'équipe", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        onRename(t.id, renameText)
                        onDismiss()
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.electricGreen)
                ) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { onDismiss() }) { Text("Annuler") }
            }
        )
    }

    if (action == TeamAction.DELETE) {
        AlertDialog(
            onDismissRequest = { onDismiss() },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = { Text("Supprimer « ${t.name} » ?", color = colors.textPrimary) },
            text = { Text("Cette action est irréversible.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(t.id)
                        onDismiss()
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical, contentColor = Color.White)
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { onDismiss() }) { Text("Annuler") }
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
