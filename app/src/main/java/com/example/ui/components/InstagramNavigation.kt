package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RegulationsCatalog
import com.example.model.NavTab
import com.example.model.SpriteMode
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

/**
 * Uber / Uber Eats Base Top Bar:
 * Pure flat surface, left brand + inline regulation selector dropdown,
 * right circular #F3F3F3 utility buttons.
 */
@Composable
fun InstagramTopBar(
    state: AnalyzerUiState,
    onTapBrand: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onSelectRegulation: (String) -> Unit,
    onOpenCustomRuleset: () -> Unit,
    onSetSpriteMode: (SpriteMode) -> Unit,
    onToggleShiny: () -> Unit,
    onToggleDarkTheme: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    var regDropdownOpen by remember { mutableStateOf(false) }
    var displayMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvasBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Brand + Uber Eats-style inline Regulation selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .clip(SoftChipShape)
                        .bounceClick(pressedScale = 0.96f, haptic = true, onClick = onTapBrand)
                        .padding(vertical = 4.dp)
                        .testTag("header_brand_home")
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Bold)) {
                                append("Poké")
                            }
                            withStyle(SpanStyle(color = colors.electricGreen, fontWeight = FontWeight.Bold)) {
                                append("Meta")
                            }
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            letterSpacing = (-0.8).sp
                        ),
                        maxLines = 1
                    )
                }

                // Inline Uber Eats-style Format dropdown pill
                Box {
                    Surface(
                        modifier = Modifier
                            .clip(PillShape)
                            .bounceClick(haptic = true) { regDropdownOpen = true }
                            .testTag("regulation_selector"),
                        shape = PillShape,
                        color = colors.surfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.electricGreen)
                            )
                            Text(
                                text = state.activeRegulation.shortName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = "Format",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = regDropdownOpen,
                        onDismissRequest = { regDropdownOpen = false },
                        modifier = Modifier
                            .width(268.dp)
                            .background(colors.surfaceCard)
                    ) {
                        RegulationsCatalog.ALL_PRESETS.forEach { preset ->
                            val isSel = preset.id == state.activeRegulation.id
                            DropdownMenuItem(
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = preset.nameFr,
                                            color = if (isSel) colors.electricGreen else colors.textPrimary,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                        Text(
                                            text = buildString {
                                                append("${preset.formatFamily} · Nv.${preset.defaultLevel}")
                                                if (preset.useStatPoints) append(" · SP ${preset.maxTotalSp}")
                                                if (preset.allowMega) append(" · Méga")
                                                if (preset.effectivePeriodFr.isNotBlank()) append(" · ${preset.effectivePeriodFr}")
                                            },
                                            color = colors.textSecondary,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                },
                                trailingIcon = if (isSel) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = colors.electricGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    regDropdownOpen = false
                                    if (preset.isCustom) onOpenCustomRuleset()
                                    else onSelectRegulation(preset.id)
                                }
                            )
                        }
                    }
                }
            }

            // Right: Clean Uber circular utility buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceMuted)
                        .bounceClick(haptic = true, onClick = onOpenAiCoach)
                        .testTag("header_ai_coach_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Coach IA",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSubtle)
                            .bounceClick(haptic = true) { displayMenuOpen = true }
                            .testTag("display_settings_menu"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Sprites",
                            tint = if (state.shinyEnabled) colors.mauve else colors.textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                        if (state.shinyEnabled) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.mauve)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = displayMenuOpen,
                        onDismissRequest = { displayMenuOpen = false },
                        modifier = Modifier
                            .width(205.dp)
                            .background(colors.surfaceCard)
                    ) {
                        Text(
                            text = "Sprites",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                        listOf(
                            SpriteMode.OFFICIAL_ARTWORK,
                            SpriteMode.HOME_3D,
                            SpriteMode.HD_2D
                        ).forEach { mode ->
                            val selected = state.spriteMode == mode
                            DropdownMenuItem(
                                modifier = Modifier.testTag("sprite_mode_${mode.name.lowercase()}"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                        contentDescription = null,
                                        tint = if (selected) colors.electricGreen else colors.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = mode.labelFr,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) colors.electricGreen else colors.textPrimary
                                    )
                                },
                                onClick = {
                                    onSetSpriteMode(mode)
                                    displayMenuOpen = false
                                }
                            )
                        }
                        HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            modifier = Modifier.testTag("toggle_shiny"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (state.shinyEnabled) colors.mauve else colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = if (state.shinyEnabled) "Shiny : activé" else "Shiny",
                                    fontWeight = if (state.shinyEnabled) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (state.shinyEnabled) colors.mauve else colors.textPrimary
                                )
                            },
                            onClick = {
                                onToggleShiny()
                                displayMenuOpen = false
                            }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceSubtle)
                        .bounceClick(haptic = true, onClick = onToggleDarkTheme)
                        .testTag("toggle_theme"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (state.isDarkTheme) "Mode clair" else "Mode sombre",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.hairline)
    }
}

/**
 * Uber / Uber Eats Bottom Navigation Bar:
 * Pure flat canvas, crisp 1.dp top divider, filled/outlined icons with clear 10.5.sp labels.
 */
@Composable
fun InstagramBottomNavBar(
    selectedSlot: Int, // 0 = Home, 1 = Team, 3 = Analysis, 4 = Profile
    hasLegalityIssues: Boolean,
    isGuest: Boolean,
    profileAvatarType: String,
    profileAvatarUrl: String,
    onSelectHome: () -> Unit,
    onSelectTeam: () -> Unit,
    onOpenCreateSheet: () -> Unit,
    onSelectAnalysis: () -> Unit,
    onSelectProfile: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val isHome = selectedSlot == 0
    val isTeam = selectedSlot == 1
    val isAnalysis = selectedSlot == 3
    val isProfile = selectedSlot == 4

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.canvasBg,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(60.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                UberNavSlot(
                    selected = isHome,
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    label = "Accueil",
                    onClick = onSelectHome,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_home")
                )

                UberNavSlot(
                    selected = isTeam,
                    selectedIcon = Icons.Filled.Groups,
                    unselectedIcon = Icons.Outlined.Groups,
                    label = "Équipe",
                    showAlertDot = hasLegalityIssues,
                    onClick = onSelectTeam,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_team")
                )

                // Center Create button — authentic Uber pitch-black rounded square/circle
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .bounceClick(pressedScale = 0.90f, haptic = true, onClick = onOpenCreateSheet)
                        .testTag("nav_tab_create"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.buttonPrimaryBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Créer",
                                tint = colors.buttonPrimaryFg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Créer",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.textMuted,
                            maxLines = 1
                        )
                    }
                }

                UberNavSlot(
                    selected = isAnalysis,
                    selectedIcon = Icons.Filled.BarChart,
                    unselectedIcon = Icons.Outlined.BarChart,
                    label = "Analyse",
                    onClick = onSelectAnalysis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_analysis")
                )

                if (isGuest) {
                    UberNavSlot(
                        selected = isProfile,
                        selectedIcon = Icons.Filled.Person,
                        unselectedIcon = Icons.Outlined.Person,
                        label = "Compte",
                        onClick = onSelectProfile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_tab_profile")
                    )
                } else {
                    val profileScale by animateFloatAsState(
                        targetValue = if (isProfile) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                        label = "profileScale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .bounceClick(pressedScale = 0.90f, haptic = true, onClick = onSelectProfile)
                            .testTag("nav_tab_profile"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            TrainerAvatarBadge(
                                avatarType = profileAvatarType,
                                avatarUrl = profileAvatarUrl,
                                contentDescription = "Compte",
                                size = 25.dp,
                                showGradientRing = isProfile,
                                ringWidth = 1.8.dp,
                                modifier = Modifier.scale(profileScale)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Compte",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isProfile) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isProfile) colors.textPrimary else colors.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UberNavSlot(
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showAlertDot: Boolean = false
) {
    val colors = PokeMetaTheme.colors
    val activeColor = colors.textPrimary
    val tint by animateColorAsState(
        targetValue = if (selected) activeColor else colors.textMuted,
        animationSpec = tween(160),
        label = "uberNavTint"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
        label = "uberNavScale"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .bounceClick(pressedScale = 0.90f, haptic = true, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box {
                Icon(
                    imageVector = if (selected) selectedIcon else unselectedIcon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier
                        .size(24.dp)
                        .scale(scale)
                )
                if (showAlertDot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-1).dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.critical)
                            .border(1.2.dp, colors.canvasBg, CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = tint,
                maxLines = 1
            )
        }
    }
}

val ANALYSIS_SUB_TABS = listOf(
    NavTab.AFFINITIES,
    NavTab.SPEED,
    NavTab.THREATS,
    NavTab.RECOMMENDATIONS,
    NavTab.AI_COACH
)

/**
 * Uber Base clean top switcher (Communauté / Atelier) with crisp gliding underline.
 */
@Composable
fun InstagramHomeModeBar(
    showCommunityFeed: Boolean,
    onSelectCommunity: () -> Unit,
    onSelectStudio: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val haptic = LocalHapticFeedback.current
    val selectedIndex = if (showCommunityFeed) 0 else 1

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.canvasBg
    ) {
        Column {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                val tabWidth = maxWidth / 2f
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "homeIndicatorOffset"
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        true to "Communauté",
                        false to "Atelier"
                    ).forEach { (isComm, label) ->
                        val selected = showCommunityFeed == isComm
                        val fg by animateColorAsState(
                            targetValue = if (selected) colors.textPrimary else colors.textMuted,
                            animationSpec = tween(160),
                            label = "homeModeFg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(),
                                    onClick = {
                                        if (!selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (isComm) onSelectCommunity() else onSelectStudio()
                                        }
                                    }
                                )
                                .testTag(if (isComm) "home_tab_community" else "home_tab_studio"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = fg
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(2.5.dp)
                        .background(colors.textPrimary)
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
        }
    }
}

/**
 * Uber Base Analysis sub-tab bar with crisp spring-gliding underline synced to pager.
 */
@Composable
fun InstagramAnalysisSubTabBar(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit
) {
    val colors = PokeMetaTheme.colors
    val haptic = LocalHapticFeedback.current
    val activeIdx = ANALYSIS_SUB_TABS.indexOf(activeTab).coerceAtLeast(0)
    val isAiActive = activeTab == NavTab.AI_COACH

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.canvasBg
    ) {
        Column {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                val tabWidth = maxWidth / ANALYSIS_SUB_TABS.size
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * activeIdx,
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "analysisIndicatorOffset"
                )
                val indicatorColor by animateColorAsState(
                    targetValue = if (isAiActive) colors.mauve else colors.textPrimary,
                    animationSpec = tween(180),
                    label = "analysisIndicatorColor"
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ANALYSIS_SUB_TABS.forEach { tab ->
                        val selected = tab == activeTab
                        val isAi = tab == NavTab.AI_COACH
                        val shortTitle = when (tab) {
                            NavTab.AFFINITIES -> "Types"
                            NavTab.SPEED -> "Vitesse"
                            NavTab.THREATS -> "Menaces"
                            NavTab.RECOMMENDATIONS -> "Conseils"
                            NavTab.AI_COACH -> "IA"
                            else -> tab.labelFr
                        }
                        val activeAccent = if (isAi) colors.mauve else colors.textPrimary
                        val fg by animateColorAsState(
                            targetValue = if (selected) activeAccent else colors.textMuted,
                            animationSpec = tween(160),
                            label = "subTabColor"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(),
                                    onClick = {
                                        if (!selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTab(tab)
                                        }
                                    }
                                )
                                .testTag("nav_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = shortTitle,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(2.5.dp)
                        .background(indicatorColor)
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
        }
    }
}

/**
 * Clean Uber-style Action Bottom Sheet with crisp hairline-separated rows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstagramCreateSheet(
    canAddPokemonToCurrentTeam: Boolean,
    canPublishActiveTeam: Boolean,
    regulationShortName: String,
    onDismiss: () -> Unit,
    onPublishActiveTeam: () -> Unit,
    onCreateEmptyTeam: () -> Unit,
    onOpenAiTeamBuilder: () -> Unit,
    onAddPokemonToTeam: () -> Unit,
    onImportPokepaste: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(PillShape)
                    .background(colors.hairline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Créer",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Surface(
                    shape = PillShape,
                    color = colors.electricGreenSoft
                ) {
                    Text(
                        text = regulationShortName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.electricGreenOnSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = colors.hairline)

            if (canPublishActiveTeam) {
                UberSheetActionRow(
                    icon = Icons.Outlined.Publish,
                    title = "Publier l'équipe",
                    iconBg = colors.electricGreenSoft,
                    iconTint = colors.electricGreen,
                    onClick = {
                        onDismiss()
                        onPublishActiveTeam()
                    },
                    modifier = Modifier.testTag("sheet_publish_team")
                )
                HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(start = 72.dp))
            }

            UberSheetActionRow(
                icon = Icons.Outlined.AutoAwesome,
                title = "Générer avec l'IA",
                iconBg = colors.mauveSoft,
                iconTint = colors.mauve,
                onClick = {
                    onDismiss()
                    onOpenAiTeamBuilder()
                },
                modifier = Modifier.testTag("sheet_create_ai_team")
            )
            HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(start = 72.dp))

            UberSheetActionRow(
                icon = Icons.Outlined.AddCircleOutline,
                title = "Nouvelle équipe",
                iconBg = colors.surfaceSubtle,
                iconTint = colors.textPrimary,
                onClick = {
                    onDismiss()
                    onCreateEmptyTeam()
                },
                modifier = Modifier.testTag("sheet_create_empty_team")
            )

            if (canAddPokemonToCurrentTeam) {
                HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(start = 72.dp))
                UberSheetActionRow(
                    icon = Icons.Outlined.CatchingPokemon,
                    title = "Ajouter un Pokémon",
                    iconBg = colors.surfaceSubtle,
                    iconTint = colors.textPrimary,
                    onClick = {
                        onDismiss()
                        onAddPokemonToTeam()
                    },
                    modifier = Modifier.testTag("sheet_add_pokemon")
                )
            }

            HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(start = 72.dp))
            UberSheetActionRow(
                icon = Icons.Outlined.FileUpload,
                title = "Importer Poképaste",
                iconBg = colors.surfaceSubtle,
                iconTint = colors.textPrimary,
                onClick = {
                    onDismiss()
                    onImportPokepaste()
                },
                modifier = Modifier.testTag("sheet_import_pokepaste")
            )
        }
    }
}

@Composable
private fun UberSheetActionRow(
    icon: ImageVector,
    title: String,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PokeMetaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}
