package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PokemonDatabase
import com.example.data.RegulationRuleset
import com.example.data.RegulationsCatalog
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

// Keep the catalogue IDs used by saved teams. Only the presentation is grouped.
internal enum class FormatFamily(val logo: Int) {
    CHAMPIONS(R.drawable.pm_format_champions),
    VGC(R.drawable.pm_format_vgc),
    BSS(R.drawable.pm_format_bss),
    MEGA(R.drawable.pm_format_mega),
    SMOGON(R.drawable.pm_format_smogon),
    CUSTOM(R.drawable.pm_format_custom)
}

internal fun formatFamily(id: String) = when {
    id.startsWith("champions_") -> FormatFamily.CHAMPIONS
    id.startsWith("vgc_") -> FormatFamily.VGC
    id == "bss_solo" -> FormatFamily.BSS
    id == "mega_national" -> FormatFamily.MEGA
    id.startsWith("smogon_") -> FormatFamily.SMOGON
    else -> FormatFamily.CUSTOM
}

private val nightLogoFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    0.80f, 0f, 0f, 0f, 51f,
    0f, 0.80f, 0f, 0f, 51f,
    0f, 0f, 0.80f, 0f, 51f,
    0f, 0f, 0f, 1f, 0f
)))

@Composable
internal fun FormatLogo(id: String, modifier: Modifier = Modifier) {
    val family = formatFamily(id)
    Image(painterResource(family.logo), contentDescription = null,
        colorFilter = if (PokeMetaTheme.colors.isDark) nightLogoFilter else null,
        modifier = modifier.testTag("format_logo_$family"))
}

private fun RegulationRuleset.variant() = when (formatFamily(id)) {
    FormatFamily.CHAMPIONS -> if (isDoubles) "Duo" else "Solo 3v3"
    FormatFamily.VGC -> shortName.replace("VGC Reg ", "Règ. ")
    FormatFamily.SMOGON -> shortName.removePrefix("Smogon ")
    else -> shortName
}

internal fun RegulationRuleset.headerLabel() = when (formatFamily(id)) {
    FormatFamily.CHAMPIONS -> shortName.removePrefix("Champions ").removeSuffix(" Solo") +
        if (isDoubles) " · Duo" else " · Solo"
    FormatFamily.CUSTOM -> "Perso"
    else -> shortName
}

private fun RegulationRuleset.groupLabel() = when (formatFamily(id)) {
    FormatFamily.CHAMPIONS -> shortName.removeSuffix(" Solo")
    FormatFamily.VGC -> "VGC"
    FormatFamily.BSS -> "BSS · Solo 3v3"
    FormatFamily.MEGA -> "Méga National"
    FormatFamily.SMOGON -> "Smogon"
    FormatFamily.CUSTOM -> "Personnalisé"
}

@Composable
internal fun RegulationOptions(
    state: AnalyzerUiState, onRefresh: () -> Unit, onSelect: (String) -> Unit, onCustom: () -> Unit
) {
    var showRules by rememberSaveable { mutableStateOf(false) }
    val c = PokeMetaTheme.colors
    BackHandler(showRules) { showRules = false }
    val pickerScroll = rememberScrollState()
    val rulesScroll = rememberScrollState()
    Column(Modifier.fillMaxWidth().verticalScroll(if (showRules) rulesScroll else pickerScroll)
        .padding(horizontal = 18.dp).padding(bottom = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showRules) {
                IconButton({ showRules = false }, Modifier.testTag("format_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour aux formats")
                }
            }
            Text(if (showRules) "Règles du format" else "Formats",
                Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            if (!showRules) {
                TextButton({ showRules = true }, modifier = Modifier.testTag("format_rules"),
                    colors = ButtonDefaults.textButtonColors(contentColor = c.mauve)) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Voir les règles", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (showRules) {
            RuleDetails(state, onRefresh)
        } else {
            FormatChoices(state, state.activeRegulation.id) { id ->
                if (id == RegulationsCatalog.DEFAULT_CUSTOM.id) onCustom() else onSelect(id)
            }
        }
    }
}

@Composable
internal fun FormatChoices(state: AnalyzerUiState, selection: String?, onSelect: (String) -> Unit) {
    val c = PokeMetaTheme.colors
    val groups = RegulationsCatalog.ALL_PRESETS.map {
        when {
            it.isCustom -> state.customRegulation
            it.id == state.activeRegulation.id -> state.activeRegulation
            else -> it
        }
    }.groupBy { formatFamily(it.id) }
    Column(Modifier.fillMaxWidth().selectableGroup().background(c.surfaceCard, BentoCardShape)
        .padding(horizontal = 16.dp, vertical = 4.dp)) {
        groups.values.forEachIndexed { index, formats ->
            if (index != 0) HorizontalDivider(color = c.hairline)
            val first = formats.first()
            val single = formats.size == 1
            val selected = first.id == selection
            val edit = first.isCustom
            val action = if (single) Modifier.clip(BentoSubCardShape)
                .selectable(selected, role = if (edit) Role.Button else Role.RadioButton) { onSelect(first.id) }
                .testTag("format_${first.id}") else Modifier
            Row(Modifier.fillMaxWidth().then(action).heightIn(min = if (single) 66.dp else 56.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FormatLogo(first.id, Modifier.size(32.dp))
                Text(first.groupLabel(), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary)
                if (!edit) {
                    Text("Niv. ${first.defaultLevel}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
                if (single) {
                    Icon(when {
                        selected -> Icons.Filled.CheckCircle
                        edit -> Icons.Outlined.Edit
                        else -> Icons.Outlined.RadioButtonUnchecked
                    }, null, Modifier.size(21.dp), tint = if (selected) c.mauve else c.textSecondary)
                }
            }
            if (!single) {
                VariantOptions(formats, selection, onSelect)
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun VariantOptions(formats: List<RegulationRuleset>, selection: String?, onSelect: (String) -> Unit) {
    val c = PokeMetaTheme.colors
    val scale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < (formats.size * 66 * scale).dp) 2 else formats.size
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            formats.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { rule ->
                        val active = selection == rule.id
                        val label = rule.variant()
                        val accessible = "${rule.groupLabel()} · $label"
                        Row(Modifier.weight(1f).clip(UberButtonShape)
                            .background(if (active) c.mauve else c.canvasBg)
                            .selectable(active, role = Role.RadioButton) { onSelect(rule.id) }
                            .semantics { contentDescription = accessible }.testTag("format_${rule.id}")
                            .heightIn(min = 48.dp).padding(horizontal = 3.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            if (active && formats.size == 2 && scale <= 1.15f) {
                                Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = c.surfaceCard)
                                Spacer(Modifier.width(5.dp))
                            }
                            Text(label, style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center, color = if (active) c.surfaceCard else c.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleDetails(state: AnalyzerUiState, onRefresh: () -> Unit) {
    val c = PokeMetaTheme.colors
    val rule = state.activeRegulation
    val champions = formatFamily(rule.id) == FormatFamily.CHAMPIONS
    val mode = if (rule.isDoubles) "Duo" else if (champions) "Solo 3v3" else "Solo"
    Column(Modifier.fillMaxWidth().background(c.surfaceCard, BentoCardShape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FormatLogo(rule.id, Modifier.size(36.dp))
            Column {
                Text(if (champions) rule.groupLabel() else rule.nameFr, style = MaterialTheme.typography.titleLarge)
                Text("$mode · Niv. ${rule.defaultLevel}", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
            }
        }
        if (rule.effectivePeriodFr.isNotBlank()) {
            Text(rule.effectivePeriodFr, style = MaterialTheme.typography.labelLarge, color = c.mauve)
        }
        HorizontalDivider(color = c.hairline)
        if (champions) {
            if (rule.useStatPoints) RuleLine("Points de stats", "${rule.maxTotalSp} SP · ${rule.maxSingleSp} par stat")
            RuleLine("Méga-Évolution", if (rule.allowMega) "Autorisée" else "Interdite")
            RuleLine("Téracristallisation", if (rule.allowTera) "Autorisée" else "Interdite")
            RuleLine("Restreints", if (rule.maxRestricted == 0) "Aucun" else "Max. ${rule.maxRestricted}")
            RuleLine("Paradoxes", if (rule.allowParadox) "Autorisés" else "Interdits")
            if (rule.allowedSubLegendaries.isNotEmpty()) {
                Text("Sous-légendaires autorisés", style = MaterialTheme.typography.titleSmall)
                Text(rule.allowedSubLegendaries.joinToString(", ") { slug ->
                    val base = slug.removeSuffix("-mega")
                    val name = PokemonDatabase.findBySlug(base)?.nameFr
                        ?: state.pokedexIndex.firstOrNull { it.slug == base }?.nameFr
                        ?: base.replaceFirstChar { it.uppercase() }
                    if (base == slug) name else "Méga-$name"
                }, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
            }
        } else {
            Text(rule.descriptionFr, style = MaterialTheme.typography.bodyLarge)
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp).background(c.surfaceCard, BentoCardShape)
        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Règles Champions", style = MaterialTheme.typography.titleSmall)
            Text(if (state.isRefreshingRegulation) "Actualisation…" else state.regulationSyncStatus.lastCheckedLabelFr,
                style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        }
        IconButton(onRefresh, Modifier.testTag("refresh_champions"), enabled = !state.isRefreshingRegulation) {
            if (state.isRefreshingRegulation) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Icon(Icons.Outlined.Refresh, "Actualiser les règles Champions", tint = c.textPrimary)
        }
    }
}

@Composable
private fun RuleLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = PokeMetaTheme.colors.textSecondary)
        Text(value, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.End)
    }
}
