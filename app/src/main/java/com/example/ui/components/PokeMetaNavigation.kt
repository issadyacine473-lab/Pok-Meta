package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.model.AppThemeId
import com.example.model.Appearance
import com.example.model.DisplayOptions
import com.example.model.NavTab
import com.example.model.SpriteMode
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

internal enum class Panel { CREATE, PREFERENCES, RULES, LIBRARY, TEMPLATES, COMMUNITY, PROFILE, LEGAL }

internal val analysisTabs = linkedMapOf(
    NavTab.AFFINITIES to "Affinités",
    NavTab.SPEED to "Vitesse",
    NavTab.THREATS to "Menaces",
    NavTab.RECOMMENDATIONS to "Conseils",
    NavTab.AI_COACH to "Coach IA"
)

@Composable
internal fun PokeMetaHeader(
    state: AnalyzerUiState,
    onHome: () -> Unit,
    onPanel: (Panel) -> Unit,
    onTab: (NavTab) -> Unit,
    onCommunity: (() -> Unit)? = null
) {
    val c = PokeMetaTheme.colors
    val compact = LocalConfiguration.current.screenWidthDp < 350
    val largeText = LocalDensity.current.fontScale > 1.15f
    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp).heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f).heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onHome)
                .testTag("header_brand_home").padding(end = 8.dp),
                contentAlignment = Alignment.CenterStart) {
                PokeMetaBrand(style = state.display.logo)
            }
            Row(
                Modifier.widthIn(max = if (compact && !largeText) 118.dp else 148.dp).heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { onPanel(Panel.RULES) }
                    .testTag("regulation_selector")
                    .wrapContentHeight().background(c.surfaceCard, PillShape)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FormatLogo(state.activeRegulation.id, Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (largeText || compact) "Format" else state.activeRegulation.headerLabel(),
                    Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.labelLarge, color = c.textPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Default.ExpandMore, "Changer le format", Modifier.size(18.dp), tint = c.textPrimary)
            }
            if (onCommunity != null) {
                IconButton(
                    onClick = onCommunity,
                    modifier = Modifier.testTag("header_community_btn")
                ) {
                    Icon(Icons.Outlined.Forum, "Communauté", tint = c.textPrimary)
                }
            }
            IconButton(onClick = { onPanel(Panel.PREFERENCES) }) {
                Icon(Icons.Outlined.Tune, "Préférences", tint = c.textPrimary)
            }
        }
        if (!state.showWelcomeHub && state.activeTab in analysisTabs) {
            val tabEntries = remember { analysisTabs.entries.toList() }
            val subTabListState = rememberLazyListState()
            val selectedIndex = tabEntries.indexOfFirst { it.key == state.activeTab }
            LaunchedEffect(selectedIndex) {
                if (selectedIndex >= 0) {
                    if (state.display.animations) subTabListState.animateScrollToItem(selectedIndex)
                    else subTabListState.scrollToItem(selectedIndex)
                }
            }
            LazyRow(
                state = subTabListState,
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(tabEntries, key = { it.key.name }) { (tab, text) ->
                    val selected = state.activeTab == tab
                    Column(
                        Modifier
                            .width(IntrinsicSize.Max)
                            .selectable(selected, role = Role.Tab) { onTab(tab) }
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = text,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp)
                                .wrapContentHeight(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            color = if (selected) c.textPrimary else c.textSecondary
                        )
                        Spacer(
                            Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (selected) c.textPrimary else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PokeMetaBottomBar(
    state: AnalyzerUiState,
    onHome: () -> Unit,
    onTab: (NavTab) -> Unit,
    onCreate: () -> Unit
) {
    val c = PokeMetaTheme.colors
    val haptics = LocalHapticFeedback.current
    val current = state.activeTab.takeUnless { state.showWelcomeHub }
    Surface(color = c.surfaceCard) {
        Column {
            HorizontalDivider(color = c.hairline)
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavButton("Accueil", "nav_home", current == null, Icons.Filled.Home, Icons.Outlined.Home, onHome)
                NavButton("Équipe", "nav_tab_team", current == NavTab.TEAM, Icons.Filled.Groups, Icons.Outlined.Groups) {
                    onTab(NavTab.TEAM)
                }
                Column(
                    Modifier.weight(1f).testTag("nav_create").bounceClick {
                        if (state.display.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCreate()
                    },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(48.dp).background(c.textPrimary, BentoSubCardShape), Alignment.Center) {
                        Icon(Icons.Default.Add, null, Modifier.size(28.dp), tint = c.surfaceCard)
                    }
                    Text("Créer", style = MaterialTheme.typography.labelMedium, color = c.textPrimary)
                }
                NavButton("Analyse", "nav_analysis", current in analysisTabs, Icons.Filled.Analytics, Icons.Outlined.Analytics) {
                    onTab(state.lastAnalysisTab)
                }
                NavButton("Profil", "nav_tab_profile", current == NavTab.PROFILE, Icons.Filled.Person, Icons.Outlined.Person) {
                    onTab(NavTab.PROFILE)
                }
            }
        }
    }
}

@Composable
private fun RowScope.NavButton(
    label: String, tag: String, active: Boolean, filled: ImageVector, outline: ImageVector, onClick: () -> Unit
) {
    val c = PokeMetaTheme.colors
    val haptics = LocalHapticFeedback.current
    val enabled = LocalDisplay.current.haptics
    val tint = if (active) c.textPrimary else c.textSecondary
    Column(
        Modifier.weight(1f).heightIn(min = 60.dp).testTag(tag)
            .selectable(active, role = Role.Tab) {
                if (enabled && !active) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
            Icon(if (active) filled else outline, null, Modifier.size(26.dp), tint = tint)
        }
        Text(
            label, style = MaterialTheme.typography.labelMedium, color = tint,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Option(
    label: String, icon: ImageVector, detail: String? = null, selected: Boolean? = null,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val c = PokeMetaTheme.colors
    Row(
        modifier.fillMaxWidth().clip(BentoSubCardShape).clickable(onClick = onClick)
            .heightIn(min = 60.dp).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = c.textPrimary)
        Column(Modifier.weight(1f)) {
            Text(label, color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
            if (!detail.isNullOrBlank()) {
                Text(detail, color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (selected == true) {
            Icon(Icons.Default.Check, "Sélectionné", tint = if (c.isDark) c.electricGreen else c.electricGreenDeep)
        } else if (selected == null) {
            Icon(Icons.Default.ChevronRight, null, tint = c.textSecondary)
        }
    }
}

@Composable
internal fun CreateOptions(
    onNew: () -> Unit, onGenerate: () -> Unit, onImport: () -> Unit, onTemplate: () -> Unit,
    onAdd: (() -> Unit)?, onPublish: (() -> Unit)?, cloudAvailable: Boolean
) {
    val c = PokeMetaTheme.colors
    PanelColumn("Créer une équipe") {
        Column(Modifier.fillMaxWidth().clip(BentoCardShape).background(c.textPrimary)
            .clickable(onClick = onNew).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Équipe vierge", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
                    color = c.surfaceCard)
                Icon(Icons.Filled.Add, null, tint = c.surfaceCard)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(6) { position ->
                    Box(Modifier.weight(1f).aspectRatio(1f).background(
                        if (position == 0) c.surfaceCard else c.surfaceCard.copy(alpha = .14f), PillShape
                    ), contentAlignment = Alignment.Center) {
                        Icon(if (position == 0) Icons.Filled.Add else Icons.Outlined.CatchingPokemon,
                            null, Modifier.size(20.dp),
                            tint = if (position == 0) c.textPrimary else c.surfaceCard.copy(alpha = .68f))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().background(c.surfaceCard, BentoCardShape).padding(8.dp)) {
            Option("Partir d’un modèle", Icons.Outlined.ContentCopy, "Reprendre une composition existante", onClick = onTemplate)
            HorizontalDivider(color = c.hairline, modifier = Modifier.padding(start = 44.dp))
            Option("Importer", Icons.Outlined.FileDownload, "Poképaste ou Pokémon Showdown", onClick = onImport)
            HorizontalDivider(color = c.hairline, modifier = Modifier.padding(start = 44.dp))
            Option("Générer avec l’IA", Icons.Outlined.AutoAwesome,
                if (cloudAvailable) "Décrire un style de jeu" else "Indisponible dans cette version", onClick = onGenerate)
        }
        if (onAdd != null || onPublish != null) {
            Text("Équipe en cours", style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 20.dp))
            if (onAdd != null) Option("Ajouter un Pokémon", Icons.Outlined.CatchingPokemon, onClick = onAdd)
            if (onPublish != null) Option("Publier mon équipe", Icons.Outlined.Share, onClick = onPublish)
        }
    }
}

@Composable
private fun DisplaySwitch(label: String, icon: ImageVector, checked: Boolean,
    modifier: Modifier = Modifier, onToggle: () -> Unit) {
    val c = PokeMetaTheme.colors
    Row(modifier.fillMaxWidth().clip(BentoSubCardShape)
        .toggleable(checked, role = Role.Switch) { onToggle() }.heightIn(min = 58.dp)
        .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = c.textPrimary)
        Text(label, Modifier.weight(1f), color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
        Switch(checked = checked, onCheckedChange = null, colors = SwitchDefaults.colors(
            checkedTrackColor = c.electricGreen, checkedThumbColor = c.canvasBg,
            uncheckedTrackColor = c.surfaceMuted, uncheckedBorderColor = c.textMuted,
            uncheckedThumbColor = c.textSecondary))
    }
}

@Composable
internal fun Preferences(
    state: AnalyzerUiState,
    configure: (DisplayOptions) -> Unit,
    onShiny: () -> Unit,
    onMode: (SpriteMode) -> Unit,
    onProfile: (() -> Unit)?,
    onOpenLegal: (() -> Unit)? = null
) {
    PanelColumn("Préférences") {
        val options = state.display
        val colors = PokeMetaTheme.colors

        if (onProfile != null) Option("Mon profil", Icons.Outlined.Person, onClick = onProfile)
        Text("Apparence", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).selectableGroup()
            .background(colors.surfaceCard, PillShape).padding(4.dp)) {
            Appearance.entries.forEach { mode ->
                val selected = mode == options.appearance
                Box(Modifier.weight(1f).clip(PillShape).background(if (selected) colors.textPrimary else Color.Transparent)
                    .selectable(selected, role = Role.RadioButton) {
                        configure(options.copy(appearance = mode, proTheme = AppThemeId.DEFAULT))
                    }
                    .testTag(if (mode == Appearance.DARK) "toggle_theme" else "theme_$mode")
                    .heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                    Text(mode.title, style = MaterialTheme.typography.labelLarge,
                        color = if (selected) colors.surfaceCard else colors.textPrimary)
                }
            }
        }

        LogoPicker(options.logo) { configure(options.copy(logo = it)) }
        Column(Modifier.fillMaxWidth().background(colors.surfaceCard, BentoCardShape).padding(vertical = 4.dp)) {
            DisplaySwitch("Vibrations", Icons.Outlined.Vibration, options.haptics) {
                configure(options.copy(haptics = !options.haptics))
            }
            DisplaySwitch("Animations", Icons.Outlined.MotionPhotosOn, options.animations) {
                configure(options.copy(animations = !options.animations))
            }
            DisplaySwitch("Pokémon chromatiques", Icons.Outlined.AutoAwesome, state.shinyEnabled,
                modifier = Modifier.testTag("toggle_shiny"), onToggle = onShiny)
        }
        Spacer(Modifier.height(12.dp))
        Text("Illustrations", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 8.dp))
        SpriteMode.entries.forEach { mode ->
            Option(
                if (mode == SpriteMode.OFFICIAL_ARTWORK) "Illustrations officielles" else mode.labelFr,
                Icons.Outlined.Image, selected = state.spriteMode == mode,
                modifier = Modifier.testTag("sprite_mode_${mode.name.lowercase()}")
            ) { onMode(mode) }
        }
        HorizontalDivider(color = colors.hairline)
        Text("Format des nouvelles équipes", style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 12.dp))
        Option("Format en cours", Icons.Outlined.Sync, selected = options.defaultFormatId == null) {
            configure(options.copy(defaultFormatId = null))
        }
        FormatChoices(state, options.defaultFormatId) { id ->
            configure(options.copy(defaultFormatId = id))
        }

        if (onOpenLegal != null) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = colors.hairline)
            Spacer(Modifier.height(10.dp))
            Option(
                label = "Mentions légales, crédits & confidentialité",
                icon = Icons.Outlined.Gavel,
                detail = "Version 2.5 · Export données & compte",
                modifier = Modifier.testTag("prefs_open_legal"),
                onClick = onOpenLegal
            )
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = colors.hairline)
        Text(
            text = "Application non officielle créée par des fans. PokéMeta n'est pas affiliée, approuvée ni sponsorisée par Nintendo, Game Freak, Creatures Inc. ou The Pokémon Company.",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
            color = colors.textMuted,
            modifier = Modifier
                .padding(top = 12.dp, bottom = 4.dp)
                .testTag("settings_unofficial_disclaimer")
        )
    }
}

@Composable
private fun PanelColumn(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 12.dp))
        content()
    }
}
