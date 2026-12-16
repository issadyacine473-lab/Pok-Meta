package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.imageLoader
import coil.request.ImageRequest
import com.example.model.Appearance
import com.example.model.PokemonType
import com.example.model.SpriteMode
import com.example.ui.components.PokemonSprite
import com.example.ui.components.TypeBadge
import com.example.ui.components.UberPrimaryButton
import com.example.ui.components.UberSecondaryButton
import com.example.ui.theme.BentoCardShape
import com.example.ui.theme.BentoSubCardShape
import com.example.ui.theme.DarkPokeMetaColors
import com.example.ui.theme.LightPokeMetaColors
import com.example.ui.theme.LocalDisplay
import com.example.ui.theme.PillShape
import com.example.ui.theme.PokeMetaTheme
import com.example.utils.SpriteResolver

private const val LATIAS_POKEDEX_ID = 380

private fun SpriteMode.onboardingTitleFr(): String =
    if (this == SpriteMode.OFFICIAL_ARTWORK) "Illustrations officielles" else labelFr

private fun SpriteMode.onboardingDetailFr(): String = when (this) {
    SpriteMode.HD_2D -> "Sprite pixel-art classique, net et immédiat."
    SpriteMode.HOME_3D -> "Modèle 3D moderne issu de Pokémon HOME."
    SpriteMode.OFFICIAL_ARTWORK -> "Illustration officielle haute définition."
}

private fun Appearance.onboardingSubtitleFr(): String = when (this) {
    Appearance.LIGHT -> "Fond blanc pur, contraste noir intense."
    Appearance.DARK -> "Fond noir profond, idéal en faible lumière."
    Appearance.SYSTEM -> "S'adapte automatiquement à ton appareil."
}

private fun Appearance.onboardingIcon(): ImageVector = when (this) {
    Appearance.LIGHT -> Icons.Outlined.LightMode
    Appearance.DARK -> Icons.Outlined.DarkMode
    Appearance.SYSTEM -> Icons.Outlined.SettingsBrightness
}

/**
 * First-login 3-step personalization flow (strict Uber black-and-white visual language).
 *
 * Step 0: Theme selection (Clair, Sombre, Système) with real-time live preview.
 * Step 1: Pokémon graphic style comparison using Latias (#380) across HD-2D, HOME 3D, and Illustrations officielles.
 * Step 2: Final confirmation preview with Latias in the chosen style and durable account persistence.
 */
@Composable
fun FirstLoginOnboardingScreen(
    currentStep: Int,
    selectedAppearance: Appearance,
    selectedSpriteMode: SpriteMode,
    isSaving: Boolean,
    onSelectAppearance: (Appearance) -> Unit,
    onSelectSpriteMode: (SpriteMode) -> Unit,
    onStepChange: (Int) -> Unit,
    onComplete: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val animations = LocalDisplay.current.animations
    val context = LocalContext.current

    // Preload all 3 Latias styles immediately so Step 2 & Step 3 render instantaneously
    LaunchedEffect(Unit) {
        val loader = context.imageLoader
        SpriteMode.entries.forEach { mode ->
            val primaryUrl = SpriteResolver.resolvePokemonUrls(LATIAS_POKEDEX_ID, mode, shiny = false).firstOrNull()
            if (primaryUrl != null) {
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(primaryUrl)
                        .build()
                )
            }
        }
    }

    BackHandler(enabled = currentStep > 0 && !isSaving) {
        onStepChange((currentStep - 1).coerceAtLeast(0))
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("first_login_onboarding_screen"),
        color = colors.canvasBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            // Top monochrome 3-segment progress bar
            Spacer(Modifier.height(16.dp))
            OnboardingProgressBar(
                currentStep = currentStep,
                totalSteps = 3
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Étape ${currentStep + 1} sur 3",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )

            // Step content with smooth Uber horizontal transition
            AnimatedContent(
                targetState = currentStep,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                transitionSpec = {
                    val forward = targetState >= initialState
                    val duration = if (animations) 260 else 0
                    val enter = fadeIn(tween(duration)) + slideInHorizontally(tween(duration)) { w ->
                        if (forward) w / 6 else -w / 6
                    }
                    val exit = fadeOut(tween(if (animations) 180 else 0)) + slideOutHorizontally(tween(duration)) { w ->
                        if (forward) -w / 8 else w / 8
                    }
                    enter togetherWith exit
                },
                label = "onboardingStepTransition"
            ) { step ->
                when (step) {
                    0 -> ThemeChoiceStep(
                        selectedAppearance = selectedAppearance,
                        onSelectAppearance = onSelectAppearance
                    )

                    1 -> SpriteStyleChoiceStep(
                        selectedSpriteMode = selectedSpriteMode,
                        onSelectSpriteMode = onSelectSpriteMode
                    )

                    else -> OnboardingConfirmationStep(
                        selectedAppearance = selectedAppearance,
                        selectedSpriteMode = selectedSpriteMode,
                        onEditTheme = { onStepChange(0) },
                        onEditStyle = { onStepChange(1) }
                    )
                }
            }

            // Bottom action bar
            HorizontalDivider(color = colors.hairline)
            Spacer(Modifier.height(14.dp))
            when (currentStep) {
                0 -> {
                    UberPrimaryButton(
                        text = "Continuer",
                        onClick = { onStepChange(1) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_theme_continue"),
                        height = 54.dp
                    )
                }

                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UberSecondaryButton(
                            text = "Retour",
                            onClick = { onStepChange(0) },
                            leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                            modifier = Modifier
                                .weight(0.42f)
                                .testTag("onboarding_style_back"),
                            height = 54.dp
                        )
                        UberPrimaryButton(
                            text = "Continuer",
                            onClick = { onStepChange(2) },
                            modifier = Modifier
                                .weight(0.58f)
                                .testTag("onboarding_style_continue"),
                            height = 54.dp
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isSaving) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = colors.buttonPrimaryBg
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.buttonPrimaryFg
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Enregistrement…",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colors.buttonPrimaryFg
                                    )
                                }
                            }
                        } else {
                            UberPrimaryButton(
                                text = "Commencer l'aventure",
                                onClick = onComplete,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_complete_cta"),
                                height = 54.dp
                            )
                        }
                        UberSecondaryButton(
                            text = "Modifier mes choix",
                            onClick = { onStepChange(1) },
                            enabled = !isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_edit_choices"),
                            height = 48.dp
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun OnboardingProgressBar(
    currentStep: Int,
    totalSteps: Int
) {
    val colors = PokeMetaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(totalSteps) { index ->
            val active = index <= currentStep
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(PillShape)
                    .background(if (active) colors.textPrimary else colors.surfaceMuted)
            )
        }
    }
}

@Composable
private fun OnboardingHeader(
    title: String,
    subtitle: String
) {
    val colors = PokeMetaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp
            ),
            color = colors.textPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun ThemeChoiceStep(
    selectedAppearance: Appearance,
    onSelectAppearance: (Appearance) -> Unit
) {
    val options = listOf(Appearance.LIGHT, Appearance.DARK, Appearance.SYSTEM)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .selectableGroup()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OnboardingHeader(
            title = "Choisis ton thème",
            subtitle = "Personnalise ton expérience."
        )

        options.forEach { mode ->
            val selected = mode == selectedAppearance
            ThemePreviewOptionCard(
                mode = mode,
                selected = selected,
                onClick = { onSelectAppearance(mode) }
            )
        }
    }
}

@Composable
private fun ThemePreviewOptionCard(
    mode: Appearance,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .testTag("onboarding_theme_${mode.name.lowercase()}"),
        shape = BentoCardShape,
        color = colors.surfaceCard,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.textPrimary else colors.hairline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ThemeMiniMockup(mode = mode)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = mode.onboardingIcon(),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.textPrimary
                    )
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
                Text(
                    text = mode.onboardingSubtitleFr(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            SelectionRadioBadge(selected = selected)
        }
    }
}

@Composable
private fun ThemeMiniMockup(mode: Appearance) {
    val borderColor = PokeMetaTheme.colors.hairline
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(width = 72.dp, height = 56.dp)
            .clip(shape)
            .border(1.dp, borderColor, shape)
    ) {
        when (mode) {
            Appearance.LIGHT -> ThemeMockupHalf(
                bg = LightPokeMetaColors.canvasBg,
                card = LightPokeMetaColors.surfaceSubtle,
                ink = LightPokeMetaColors.textPrimary,
                muted = LightPokeMetaColors.textMuted,
                modifier = Modifier.fillMaxSize()
            )

            Appearance.DARK -> ThemeMockupHalf(
                bg = DarkPokeMetaColors.canvasBg,
                card = DarkPokeMetaColors.surfaceCard,
                ink = DarkPokeMetaColors.textPrimary,
                muted = DarkPokeMetaColors.textMuted,
                modifier = Modifier.fillMaxSize()
            )

            Appearance.SYSTEM -> Row(modifier = Modifier.fillMaxSize()) {
                ThemeMockupHalf(
                    bg = LightPokeMetaColors.canvasBg,
                    card = LightPokeMetaColors.surfaceSubtle,
                    ink = LightPokeMetaColors.textPrimary,
                    muted = LightPokeMetaColors.textMuted,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ThemeMockupHalf(
                    bg = DarkPokeMetaColors.canvasBg,
                    card = DarkPokeMetaColors.surfaceCard,
                    ink = DarkPokeMetaColors.textPrimary,
                    muted = DarkPokeMetaColors.textMuted,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun ThemeMockupHalf(
    bg: Color,
    card: Color,
    ink: Color,
    muted: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(bg)
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(6.dp)
                .clip(PillShape)
                .background(ink)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(card)
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(4.dp)
                    .clip(PillShape)
                    .background(muted)
                    .align(Alignment.CenterStart)
            )
        }
    }
}

@Composable
private fun SpriteStyleChoiceStep(
    selectedSpriteMode: SpriteMode,
    onSelectSpriteMode: (SpriteMode) -> Unit
) {
    val modes = listOf(
        SpriteMode.OFFICIAL_ARTWORK,
        SpriteMode.HOME_3D,
        SpriteMode.HD_2D
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .selectableGroup()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OnboardingHeader(
            title = "Choisis ton style",
            subtitle = "Découvre tes Pokémon comme tu les aimes."
        )

        modes.forEach { mode ->
            val selected = mode == selectedSpriteMode
            LatiasStyleComparisonCard(
                mode = mode,
                selected = selected,
                onClick = { onSelectSpriteMode(mode) }
            )
        }
    }
}

@Composable
private fun LatiasStyleComparisonCard(
    mode: SpriteMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .testTag("onboarding_sprite_${mode.name.lowercase()}"),
        shape = BentoCardShape,
        color = colors.surfaceCard,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.textPrimary else colors.hairline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Large studio stage for Latias so visual differences between HD-2D, HOME 3D & Official Artwork are unmistakable
            Surface(
                modifier = Modifier.size(108.dp),
                shape = BentoSubCardShape,
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.hairline)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    PokemonSprite(
                        pokemonId = LATIAS_POKEDEX_ID,
                        contentDescription = "Latias — ${mode.onboardingTitleFr()}",
                        primaryType = PokemonType.DRAGON,
                        spriteMode = mode,
                        shiny = false,
                        size = 98.dp,
                        clean = true
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = mode.onboardingTitleFr(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mode.onboardingDetailFr(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                if (selected) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Sélectionné",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
            }

            SelectionRadioBadge(selected = selected)
        }
    }
}

@Composable
private fun OnboardingConfirmationStep(
    selectedAppearance: Appearance,
    selectedSpriteMode: SpriteMode,
    onEditTheme: () -> Unit,
    onEditStyle: () -> Unit
) {
    val colors = PokeMetaTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OnboardingHeader(
            title = "Tout est prêt.",
            subtitle = "Ton aventure peut commencer."
        )

        // Final studio showcase card with Latias in chosen style on active theme
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = BentoCardShape,
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(184.dp)
                        .clip(BentoSubCardShape)
                        .background(colors.surfaceSubtle)
                        .border(1.dp, colors.hairline, BentoSubCardShape),
                    contentAlignment = Alignment.Center
                ) {
                    PokemonSprite(
                        pokemonId = LATIAS_POKEDEX_ID,
                        contentDescription = "Aperçu final de Latias en ${selectedSpriteMode.onboardingTitleFr()}",
                        primaryType = PokemonType.DRAGON,
                        spriteMode = selectedSpriteMode,
                        shiny = false,
                        size = 166.dp,
                        clean = true
                    )
                }

                Text(
                    text = "Latias",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TypeBadge(type = PokemonType.DRAGON)
                    TypeBadge(type = PokemonType.PSYCHIC)
                }
            }
        }

        // Editable summary rows
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = BentoCardShape,
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ConfirmationSummaryRow(
                    label = "Thème",
                    value = selectedAppearance.title,
                    testTag = "onboarding_summary_edit_theme",
                    onClick = onEditTheme
                )
                HorizontalDivider(
                    color = colors.hairline,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                ConfirmationSummaryRow(
                    label = "Style des Pokémon",
                    value = selectedSpriteMode.onboardingTitleFr(),
                    testTag = "onboarding_summary_edit_style",
                    onClick = onEditStyle
                )
            }
        }

        Text(
            text = "Tu pourras modifier ces préférences à tout moment dans les paramètres.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun ConfirmationSummaryRow(
    label: String,
    value: String,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "Modifier",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary
        )
    }
}

@Composable
private fun SelectionRadioBadge(selected: Boolean) {
    val colors = PokeMetaTheme.colors
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (selected) colors.textPrimary else Color.Transparent)
            .border(
                width = if (selected) 0.dp else 1.5.dp,
                color = if (selected) Color.Transparent else colors.hairline,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Sélectionné",
                tint = colors.canvasBg,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
