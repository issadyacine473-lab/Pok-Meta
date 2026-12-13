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
    error: String?,
    onImport: (String) -> Boolean
) {
    val colors = PokeMetaTheme.colors
    var pasteText by remember { mutableStateOf(currentExportText) }
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Import / Export Poképaste", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Copiez votre Poképaste ci-dessous ou collez une équipe Showdown (EN & FR) pour l'importer en un clic.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                if(error!=null) Text(error,color=colors.critical,modifier=Modifier.heightIn(max=100.dp).verticalScroll(rememberScrollState()))
                OutlinedTextField(
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    shape = BentoSubCardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    textStyle = MonoSmallStyle.copy(color = colors.textPrimary, fontSize = 11.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricGreen,
                        unfocusedBorderColor = colors.hairline,
                        focusedContainerColor = colors.surfaceSubtle,
                        unfocusedContainerColor = colors.surfaceSubtle
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { clipboard.setText(AnnotatedString(currentExportText)) },
                        shape = PillShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.surfaceSubtle,
                            contentColor = colors.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Copier", style = MaterialTheme.typography.labelSmall)
                    }
                    FilledTonalButton(
                        onClick = { pasteText = "" },
                        shape = PillShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.surfaceSubtle,
                            contentColor = colors.textSecondary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Effacer", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (onImport(pasteText)) onDismiss() },
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricGreen,
                    contentColor = if (colors.isDark) Color(0xFF062113) else Color.White
                )
            ) {
                Text("Importer")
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
    error: String?,
    onImportLink: (String) -> Boolean
) {
    val colors = PokeMetaTheme.colors
    var inputCode by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Partager l'équipe", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Votre lien compact encodé :", style = MaterialTheme.typography.labelMedium, color = colors.mauve)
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
                        onClick = { clipboard.setText(AnnotatedString(shareLink)) },
                        shape = PillShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.surfaceSubtle,
                            contentColor = colors.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copier lien", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "$shareLink\n\n$pokepaste")
                            }
                            context.startActivity(Intent.createChooser(send, "Partager l'équipe PokéMeta"))
                        },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.electricGreen,
                            contentColor = if (colors.isDark) Color(0xFF062113) else Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Envoyer", style = MaterialTheme.typography.labelSmall)
                    }
                }

                HorizontalDivider(color = colors.hairline)

                Text("Charger un lien reçu :", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                if(error!=null) Text(error,color=colors.critical,modifier=Modifier.heightIn(max=100.dp).verticalScroll(rememberScrollState()))
                OutlinedTextField(
                    value = inputCode,
                    onValueChange = { inputCode = it },
                    placeholder = { Text("Coller le code d'équipe…", color = colors.textMuted) },
                    shape = PillShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (inputCode.isNotBlank()) {
                Button(
                    onClick = { if (onImportLink(inputCode)) onDismiss() },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.mauve,
                        contentColor = Color.White
                    )
                ) { Text("Charger") }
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
    onDismiss: () -> Unit,
    onCopy: (String) -> Unit,
    onSave: (String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Sauvegarder l'équipe", color = colors.textPrimary) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom de l'équipe") },
                shape = PillShape,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(name); onDismiss() },
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricGreen,
                    contentColor = if (colors.isDark) Color(0xFF062113) else Color.White
                )
            ) { Text("Sauvegarder") }
        },
        dismissButton = {
            Row {
                TextButton(onClick={ onCopy(name);onDismiss() }) { Text("Sauvegarder sous") }
                TextButton(onClick=onDismiss) { Text("Annuler") }
            }
        }
    )
}

@Composable
fun SavedTeamsListDialog(
    teams: List<SavedTeam>,
    activeTeamId: String,
    onDismiss: () -> Unit,
    current: SavedTeam,
    onSelect: (SavedTeam) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var pending by remember { mutableStateOf<SavedTeam?>(null) }
    var query by remember { mutableStateOf("") }
    var alpha by remember { mutableStateOf(false) }
    var comparing by remember { mutableStateOf(false) }
    val filtered=teams.filter { it.name.contains(query,true) || it.members.any { m -> m.species.nameFr.contains(query,true) } }
    val sorted=if(alpha) filtered.sortedBy { it.name.lowercase() } else filtered.sortedByDescending { it.modifiedAt }
    pending?.let { t ->
        AlertDialog(onDismissRequest={pending=null},title={ Text("Supprimer « "+t.name+" » ?") },
            confirmButton={TextButton(onClick={onDelete(t.id);pending=null}) {Text("Supprimer")} },
            dismissButton={TextButton(onClick={pending=null}) {Text("Annuler")} })
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Mes équipes ("+teams.size+")", color = colors.textPrimary) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(query,{query=it},singleLine=true,label={Text("Équipe ou Pokémon")})
                    Row {
                        TextButton(onClick={alpha=!alpha}) {Text(if(alpha)"Tri A–Z" else "Plus récentes")}
                        TextButton(onClick={comparing=!comparing}) {Text("Comparer")}
                    }
                }
                items(sorted, key = { it.id }) { team ->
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
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if(team.modifiedAt>0) Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(team.modifiedAt)),style=MaterialTheme.typography.labelSmall)
                                if(comparing){
                                    val other=team.members.map { it.species.nameFr }.toSet()
                                    val mine=current.members.map { it.species.nameFr }.toSet()
                                    Text("En commun : "+mine.intersect(other).size+" · Ajouts : "+(other-mine).joinToString()+" · Retraits : "+(mine-other).joinToString())
                                }
                                Text(
                                    text = team.name,
                                    style = MaterialTheme.typography.titleSmall,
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
                            if (!team.id.startsWith("preset_")) {
                                IconButton(onClick = { pending=team }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = colors.critical)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = colors.mauve) }
        }
    )
}

@Composable
fun CustomRulesetDialog(
    currentCustom: RegulationRuleset,
    onDismiss: () -> Unit,
    onApply: (RegulationRuleset) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var maxRestricted by remember { mutableIntStateOf(currentCustom.maxRestricted) }
    var allowMega by remember { mutableStateOf(currentCustom.allowMega) }
    var allowTera by remember { mutableStateOf(currentCustom.allowTera) }
    var allowParadox by remember { mutableStateOf(currentCustom.allowParadox) }
    var allowSubLeg by remember { mutableStateOf(currentCustom.allowSubLegendaries) }
    var itemClause by remember { mutableStateOf(currentCustom.itemClause) }
    var level50 by remember { mutableStateOf(currentCustom.defaultLevel == 50) }
    var jsonText by remember { mutableStateOf(currentCustom.toJsonString()) }
    var jsonError by remember { mutableStateOf<String?>(null) }

    fun syncJsonFromToggles() {
        val updated = currentCustom.copy(
            maxRestricted = maxRestricted,
            allowMega = allowMega,
            allowTera = allowTera,
            allowParadox = allowParadox,
            allowSubLegendaries = allowSubLeg,
            itemClause = itemClause,
            defaultLevel = if (level50) 50 else 100
        )
        jsonText = updated.toJsonString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Mode personnalisé (JSON)", color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quota Restreints : $maxRestricted", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(0, 1, 2, 6).forEach { q ->
                            val sel = maxRestricted == q
                            Surface(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .clickable { maxRestricted = q; syncJsonFromToggles() },
                                shape = PillShape,
                                color = if (sel) colors.mauve else colors.surfaceSubtle
                            ) {
                                Text(
                                    text = "$q",
                                    style = MonoSmallStyle,
                                    color = if (sel) Color.White else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                RuleToggleRow("Méga-Évolutions autorisées", allowMega) { allowMega = it; syncJsonFromToggles() }
                RuleToggleRow("Téracristallisation active", allowTera) { allowTera = it; syncJsonFromToggles() }
                RuleToggleRow("Paradoxes autorisés", allowParadox) { allowParadox = it; syncJsonFromToggles() }
                RuleToggleRow("Sous-Légendaires autorisés", allowSubLeg) { allowSubLeg = it; syncJsonFromToggles() }
                RuleToggleRow("Item Clause (objets uniques)", itemClause) { itemClause = it; syncJsonFromToggles() }
                RuleToggleRow("Niveau 50 (sinon Nv. 100)", level50) { level50 = it; syncJsonFromToggles() }

                Text("Édition / Import JSON direct :", style = MaterialTheme.typography.labelMedium, color = colors.mauve)
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it; jsonError = null },
                    shape = BentoSubCardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp),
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
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = colors.mauve, contentColor = Color.White)
            ) { Text("Appliquer") }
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
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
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
