package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.*
import com.example.model.isExample
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun CloudSyncScreen(
    state: AnalyzerUiState,
    isSignedIn: Boolean,
    syncSummary: CloudSyncSummary,
    onSyncNow: () -> Unit,
    onResolveConflict: (SyncConflict, ConflictResolutionChoice) -> Unit,
    onOpenSignInInfo: () -> Unit
) {
    val c = PokeMetaTheme.colors
    val timeFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cloud_sync_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("sync_status_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = BentoCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isSignedIn) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = if (isSignedIn) c.textPrimary else c.textMuted
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isSignedIn) "Cloud Sync Firebase actif" else "Compte Google requis",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary
                            )
                            Text(
                                text = if (syncSummary.lastSyncedAtEpochMs > 0L) {
                                    "Dernière synchro : ${timeFmt.format(Date(syncSummary.lastSyncedAtEpochMs))}"
                                } else {
                                    syncSummary.statusMessageFr
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SyncKpiPill(
                            label = "Équipes locales",
                            value = "${state.savedTeams.count { !it.isExample }}",
                            modifier = Modifier.weight(1f)
                        )
                        SyncKpiPill(
                            label = "Tournois",
                            value = "${state.tournamentDossiers.size}",
                            modifier = Modifier.weight(1f)
                        )
                        SyncKpiPill(
                            label = "Conflits",
                            value = "${syncSummary.conflicts.size}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (isSignedIn) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !syncSummary.isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_cloud_sync_now"),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.buttonPrimaryBg,
                                contentColor = c.buttonPrimaryFg
                            )
                        ) {
                            if (syncSummary.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = c.buttonPrimaryFg
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Synchronisation en cours…")
                            } else {
                                Icon(Icons.Outlined.Sync, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Synchroniser maintenant")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onOpenSignInInfo,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = PillShape
                        ) {
                            Text("Se connecter avec Google (Profil)")
                        }
                    }
                }
            }
        }

        if (syncSummary.conflicts.isNotEmpty()) {
            item("conflicts_header") {
                Text(
                    text = "Conflits de versions à résoudre",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary
                )
            }
            items(syncSummary.conflicts, key = { it.teamId }) { conflict ->
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("sync_conflict_${conflict.teamId}"),
                    shape = BentoSubCardShape,
                    color = c.surfaceCard,
                    border = BorderStroke(1.dp, c.hairline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = conflict.localTeam.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Text(
                            text = "Local (${conflict.localTeam.members.size} Pokémon · ${timeFmt.format(Date(conflict.localUpdatedAtMs))})\n" +
                                "Cloud (${conflict.cloudTeam.members.size} Pokémon · ${timeFmt.format(Date(conflict.cloudUpdatedAtMs))})",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onResolveConflict(conflict, ConflictResolutionChoice.KEEP_LOCAL) },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, c.hairline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) { Text("Local", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { onResolveConflict(conflict, ConflictResolutionChoice.USE_CLOUD) },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, c.hairline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) { Text("Cloud", style = MaterialTheme.typography.labelSmall) }
                            Button(
                                onClick = { onResolveConflict(conflict, ConflictResolutionChoice.MERGE_BOTH) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) { Text("Les deux", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }

        item("privacy_guarantees") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = BentoSubCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Protection des données privées",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.textPrimary
                    )
                    Text(
                        text = "• Vos équipes privées, dossiers de tournoi et préférences sont isolés sous votre identifiant Firebase Auth.\n" +
                            "• Une sauvegarde locale reste toujours disponible hors ligne.\n" +
                            "• En cas d'expiration de PokéMeta Pro, aucune donnée personnelle n'est supprimée.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncKpiPill(label: String, value: String, modifier: Modifier = Modifier) {
    val c = PokeMetaTheme.colors
    Column(
        modifier = modifier
            .background(c.surfaceElevated, SoftChipShape)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MonoStatStyle, color = c.textPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
    }
}

@Composable
internal fun LegalAndCreditsScreen(
    isSignedIn: Boolean,
    isDeletingAccount: Boolean,
    onExportPersonalDataJson: () -> String,
    onDeleteAccount: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val c = PokeMetaTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmDeleteStep by remember { mutableIntStateOf(0) }

    // Zero-permission SAF JSON export launcher
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = withContext(Dispatchers.Default) { onExportPersonalDataJson() }
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                        }
                        true
                    }.getOrDefault(false)
                }
                onFeedback(
                    if (ok) "Export JSON enregistré sur votre appareil."
                    else "Impossible d'enregistrer l'export JSON."
                )
            }
        }
    }

    if (confirmDeleteStep > 0) {
        AlertDialog(
            onDismissRequest = { confirmDeleteStep = 0 },
            containerColor = c.surfaceCard,
            title = {
                Text(
                    text = if (confirmDeleteStep == 1) "Supprimer votre compte ?" else "Confirmation définitive",
                    color = c.textPrimary
                )
            },
            text = {
                Text(
                    text = if (confirmDeleteStep == 1) {
                        "Cette action supprimera votre profil Dresseur, vos équipes privées synchronisées dans le cloud, vos dossiers tournoi cloud et votre compte Firebase Auth. Pensez à exporter vos données JSON avant."
                    } else {
                        "Confirmez-vous la suppression définitive de votre compte PokéMeta et des données cloud associées ?"
                    },
                    color = c.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (confirmDeleteStep == 1) {
                            confirmDeleteStep = 2
                        } else {
                            confirmDeleteStep = 0
                            onDeleteAccount()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.critical),
                    modifier = Modifier.testTag("btn_confirm_delete_account")
                ) {
                    Text(if (confirmDeleteStep == 1) "Continuer" else "Supprimer définitivement")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteStep = 0 }) { Text("Annuler") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("legal_credits_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("disclaimer_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = BentoCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Gavel, null, tint = c.textPrimary)
                        Text(
                            text = "Mention officielle d'indépendance",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary
                        )
                    }
                    Text(
                        text = "Application non officielle créée par des fans. PokéMeta n'est pas affiliée, approuvée ni sponsorisée par Nintendo, Game Freak, Creatures Inc. ou The Pokémon Company.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary,
                        modifier = Modifier.testTag("legal_unofficial_disclaimer")
                    )
                    Text(
                        text = "PokéMeta 2.5 — Plateforme d'intelligence stratégique Pokémon.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
            }
        }

        item("credits_sources") {
            LegalInfoSection(
                title = "Crédits, sources Live Meta & licences",
                body = "• PokéAPI (pokeapi.co) : données espèces, statistiques de base, talents et attaques (licence BSD-3).\n" +
                    "• Smogon Usage Statistics (smogon.com/stats) : statistiques mensuelles d'utilisation, partenaires, objets et contres réels.\n" +
                    "• Pokémon Showdown : formats compétitifs, syntaxe Poképaste et références de sprites.\n" +
                    "• Architecture d'assets remplaçables : tous les sprites et ressources visuelles sont résolus via un catalogue centralisé sans dépendance rigide, garantissant la conformité Play Store."
            )
        }

        item("privacy_policy") {
            LegalInfoSection(
                title = "Politique de confidentialité",
                body = "• Données locales : vos équipes, historiques, dossiers de tournoi et préférences sont stockés localement sur votre appareil via Android DataStore.\n" +
                    "• Compte & Cloud (optionnel) : la connexion Google via Jetpack Credential Manager permet d'accéder à la Communauté et au Cloud Sync privé sous votre identifiant Firebase Auth.\n" +
                    "• Sécurité : aucune clé API privée n'est stockée dans l'APK. Le Coach IA fonctionne via Firebase AI Logic + App Check.\n" +
                    "• Permissions minimales : aucun accès large au stockage (export JSON via le sélecteur système Android SAF)."
            )
        }

        item("terms_of_use") {
            LegalInfoSection(
                title = "Conditions générales d'utilisation & PokéMeta Pro",
                body = "• Offre Free : inclut l'éditeur, l'analyse complète, Dynamic Discovery (12h), Live Meta (24h), la communauté et 5 versions d'historique.\n" +
                    "• Offre PokéMeta Pro : 2,99 €/mois ou 24,99 €/an (~30 % d'économie), facturée via Google Play Billing une fois activée en production. Renouvellement automatique annulable à tout moment depuis Google Play.\n" +
                    "• Conservation des données : l'expiration ou l'annulation de PokéMeta Pro ne supprime jamais vos équipes, historiques ou notes personnelles.\n" +
                    "• Modération communautaire : tout contenu inapproprié peut être signalé et tout auteur peut être bloqué instantanément."
            )
        }

        item("data_portability_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = BentoCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Vos données personnelles",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Exportez l'ensemble de vos équipes sauvegardées, historiques, dossiers de tournoi et préférences au format JSON portable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                exportJsonLauncher.launch("pokemeta_export_$stamp.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("btn_export_personal_data"),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.buttonPrimaryBg,
                                contentColor = c.buttonPrimaryFg
                            )
                        ) {
                            Icon(Icons.Outlined.Download, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exporter JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val file = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "user_exports").apply { mkdirs() }
                                        val outFile = File(dir, "pokemeta_backup.json")
                                        outFile.writeText(onExportPersonalDataJson(), Charsets.UTF_8)
                                        outFile
                                    }
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Partager ma sauvegarde PokéMeta"))
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = PillShape
                        ) {
                            Icon(Icons.Outlined.Share, "Partager", Modifier.size(18.dp))
                        }
                    }

                    if (isSignedIn) {
                        HorizontalDivider(color = c.hairline, modifier = Modifier.padding(vertical = 4.dp))
                        OutlinedButton(
                            onClick = { confirmDeleteStep = 1 },
                            enabled = !isDeletingAccount,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_delete_account"),
                            shape = PillShape,
                            border = BorderStroke(1.dp, c.critical),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.critical)
                        ) {
                            if (isDeletingAccount) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.critical)
                                Spacer(Modifier.width(8.dp))
                                Text("Suppression en cours…")
                            } else {
                                Icon(Icons.Outlined.DeleteForever, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Supprimer mon compte et mes données cloud")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalInfoSection(title: String, body: String) {
    val c = PokeMetaTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = BentoSubCardShape,
        color = c.surfaceCard,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
            Text(body, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        }
    }
}
