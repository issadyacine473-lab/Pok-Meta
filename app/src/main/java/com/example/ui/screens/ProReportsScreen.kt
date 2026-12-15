package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.TournamentDossier
import com.example.engine.ProAnalyticsEngine
import com.example.pdf.*
import com.example.pro.ProModule
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ProReportsScreen(
    state: AnalyzerUiState,
    dossiers: List<TournamentDossier>,
    initialTournamentDossier: TournamentDossier? = null,
    onFeedback: (String) -> Unit
) {
    val c = PokeMetaTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var reportType by remember(initialTournamentDossier) {
        mutableStateOf(if (initialTournamentDossier != null) PdfReportType.TOURNOI else PdfReportType.COMPLET)
    }
    var themeMode by remember { mutableStateOf(PdfThemeMode.PREMIUM_DARK) }
    var selectedSections by remember { mutableStateOf(PdfSection.entries.toSet()) }
    var selectedDossier by remember(initialTournamentDossier, dossiers) {
        mutableStateOf(initialTournamentDossier ?: dossiers.firstOrNull())
    }
    var isGenerating by remember { mutableStateOf(false) }
    var generatedReport by remember { mutableStateOf<GeneratedPdfReport?>(null) }

    val previewPalette = remember(themeMode, c, state.display.proTheme, state.entitlement) {
        ProReportPdfGenerator.resolvePdfColors(
            themeMode = themeMode,
            appDark = c.isDark,
            appThemeId = state.display.proTheme,
            isProActive = state.entitlement.hasAccess(ProModule.CUSTOM_THEMES)
        )
    }

    // Zero-permission Android Storage Access Framework (SAF) local save launcher
    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val report = generatedReport
        if (uri != null && report != null && report.file.exists()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            report.file.inputStream().use { input -> input.copyTo(out) }
                        }
                        true
                    }.getOrDefault(false)
                }
                onFeedback(if (ok) "Rapport PDF enregistré sur l'appareil." else "Échec de l'enregistrement du PDF.")
            }
        }
    }

    fun generateNow(afterAction: ((GeneratedPdfReport) -> Unit)? = null) {
        if (state.members.isEmpty()) {
            onFeedback("Ajoutez au moins un Pokémon avant de générer un rapport PDF.")
            return
        }
        scope.launch {
            isGenerating = true
            val compareTarget = if (reportType == PdfReportType.COMPARATIF) {
                state.savedTeams.firstOrNull { it.id != state.activeTeamId && it.members.isNotEmpty() }?.let { other ->
                    withContext(Dispatchers.Default) {
                        ProAnalyticsEngine.compareTeams(
                            teamAName = state.teamName,
                            teamAMembers = state.members,
                            teamBName = other.name,
                            teamBMembers = other.members,
                            regulation = state.activeRegulation,
                            liveMeta = state.metaSyncMetadata.snapshot
                        )
                    }
                }
            } else null

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    ProReportPdfGenerator.generate(
                        context = context,
                        teamName = state.teamName,
                        members = state.members,
                        analysis = state.analysis,
                        metaSync = state.metaSyncMetadata,
                        config = ProReportConfig(
                            reportType = reportType,
                            themeMode = themeMode,
                            selectedSections = selectedSections,
                            compareTeam = compareTarget,
                            tournamentDossier = selectedDossier
                        ),
                        palette = previewPalette
                    )
                }.getOrNull()
            }
            isGenerating = false
            if (result != null) {
                generatedReport = result
                onFeedback("Rapport PDF A4 généré (${result.pageCount} page(s) · ${result.byteSize / 1024} Ko).")
                afterAction?.invoke(result)
            } else {
                onFeedback("Impossible de générer le rapport PDF.")
            }
        }
    }

    fun sharePdf(report: GeneratedPdfReport) {
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                report.file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Rapport PokéMeta Pro — ${state.teamName}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Partager le rapport PDF PokéMeta Pro"))
        }.onFailure {
            onFeedback("Partage indisponible sur cet appareil.")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pro_reports_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1) Report Type Selector
        item("report_type") {
            Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Type de rapport A4", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PdfReportType.entries) { type ->
                            FilterChip(
                                selected = reportType == type,
                                onClick = { reportType = type },
                                label = { Text(type.labelFr) },
                                modifier = Modifier.testTag("pdf_type_${type.name.lowercase()}")
                            )
                        }
                    }
                    Text(reportType.descriptionFr, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
            }
        }

        // 2) PDF Theme Mode Selector (App Theme / Premium Dark / Print Edition)
        item("pdf_theme") {
            Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Thème du document PDF", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    PdfThemeMode.entries.forEach { mode ->
                        val sel = themeMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BentoSubCardShape)
                                .background(if (sel) c.electricGreenSoft else c.surfaceElevated)
                                .border(1.dp, if (sel) c.electricGreen else c.hairline, BentoSubCardShape)
                                .clickable { themeMode = mode }
                                .testTag("pdf_theme_${mode.name.lowercase()}")
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(mode.labelFr, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                                Text(mode.subtitleFr, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            RadioButton(selected = sel, onClick = null)
                        }
                    }
                }
            }
        }

        // 3) Selectable Sections
        item("pdf_sections") {
            Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("3. Sections incluses", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    PdfSection.entries.forEach { sec ->
                        val checked = sec in selectedSections
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SoftChipShape)
                                .clickable {
                                    selectedSections = if (checked && selectedSections.size > 1) {
                                        selectedSections - sec
                                    } else {
                                        selectedSections + sec
                                    }
                                }
                                .testTag("pdf_section_${sec.name.lowercase()}")
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Text("${sec.number}. ${sec.titleFr}", style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                        }
                    }
                }
            }
        }

        // 4) Live Visual Preview Card matching exact PDF palette
        item("pdf_preview") {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("pdf_preview_card"),
                shape = BentoCardShape,
                color = previewPalette.canvasBg,
                border = BorderStroke(1.dp, previewPalette.electricGreen.copy(alpha = 0.6f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "APERÇU A4 · ${themeMode.labelFr.uppercase()}",
                        style = MonoSmallStyle,
                        color = previewPalette.electricGreen
                    )
                    Surface(
                        shape = BentoSubCardShape,
                        color = previewPalette.surfaceCard,
                        border = BorderStroke(1.dp, previewPalette.hairline)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("POKÉMETA PRO · ${reportType.labelFr.uppercase()}", style = MonoSmallStyle, color = previewPalette.electricGreen)
                            Text(state.teamName, style = MaterialTheme.typography.titleLarge, color = previewPalette.textPrimary)
                            Text(
                                "${state.activeRegulation.nameFr} · Score ${state.analysis.scores.overall}/100 · ${selectedSections.size} section(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = previewPalette.textSecondary
                            )
                            Text(
                                "Live Meta : ${state.metaSyncMetadata.sourceLabelFr} (${state.metaSyncMetadata.publicationDateLabelFr.ifBlank { state.metaSyncMetadata.lastUpdatedLabelFr }})",
                                style = MaterialTheme.typography.labelSmall,
                                color = previewPalette.textMuted
                            )
                        }
                    }
                    if (generatedReport != null) {
                        Text(
                            "Dernier PDF prêt : ${generatedReport!!.pageCount} page(s) A4 · ${generatedReport!!.byteSize / 1024} Ko · Texte sélectionnable & vectoriel",
                            style = MaterialTheme.typography.labelSmall,
                            color = previewPalette.electricGreen
                        )
                    }
                }
            }
        }

        // 5) Export, Save Local & Share Actions (Zero Storage Permissions)
        item("pdf_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { generateNow() },
                    enabled = !isGenerating && state.members.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("btn_generate_pdf"),
                    shape = UberButtonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.buttonPrimaryFg)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isGenerating) "Rendu vectoriel A4…" else "Générer le rapport PDF (hors ligne)")
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val ready = generatedReport
                            if (ready != null) {
                                savePdfLauncher.launch(ready.file.name)
                            } else {
                                generateNow { created -> savePdfLauncher.launch(created.file.name) }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_save_pdf_local"),
                        shape = UberButtonShape
                    ) {
                        Icon(Icons.Outlined.SaveAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enregistrer")
                    }
                    OutlinedButton(
                        onClick = {
                            val ready = generatedReport
                            if (ready != null) {
                                sharePdf(ready)
                            } else {
                                generateNow { created -> sharePdf(created) }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_share_pdf"),
                        shape = UberButtonShape
                    ) {
                        Icon(Icons.Outlined.Share, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Partager")
                    }
                }
            }
        }
    }
}
