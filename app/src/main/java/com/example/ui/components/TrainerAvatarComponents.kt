package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.PokemonDatabase
import com.example.data.TrainerAvatarCatalog
import com.example.model.PokedexIndexEntry
import com.example.ui.theme.*

/**
 * Clean Uber Base Circular Trainer or Pokémon Sprite Avatar (PDP).
 */
@Composable
fun TrainerAvatarBadge(
    avatarType: String,
    avatarUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    showGradientRing: Boolean = false,
    ringWidth: Dp = 2.dp
) {
    val colors = PokeMetaTheme.colors
    val context = LocalContext.current
    val isTrainer = avatarType != "pokemon"
    val safeUrl = avatarUrl.ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.url }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (showGradientRing) {
                    Modifier.border(width = ringWidth, color = colors.textPrimary, shape = CircleShape)
                } else {
                    Modifier.border(1.dp, colors.hairline, CircleShape)
                }
            )
            .padding(if (showGradientRing) ringWidth + 1.5.dp else 1.dp)
            .clip(CircleShape)
            .background(colors.surfaceMuted),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(safeUrl)
                .crossfade(160)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            filterQuality = if (isTrainer) FilterQuality.None else FilterQuality.High,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isTrainer) 1.dp else 2.dp),
            loading = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isTrainer) Icons.Default.Person else Icons.Default.CatchingPokemon,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(size * 0.48f)
                    )
                }
            },
            error = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isTrainer) Icons.Default.Person else Icons.Default.CatchingPokemon,
                        contentDescription = contentDescription,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(size * 0.50f)
                    )
                }
            }
        )
    }
}

/**
 * Uber Base Modal Picker allowing users to choose ANY official Trainer sprite or Pokémon sprite as their PDP.
 */
@Composable
fun AvatarSpritePickerDialog(
    currentAvatarType: String,
    currentAvatarId: String,
    pokedexIndex: List<PokedexIndexEntry>,
    onDismiss: () -> Unit,
    onSelectAvatar: (avatarType: String, avatarId: String, avatarUrl: String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var selectedTab by remember { mutableIntStateOf(if (currentAvatarType == "pokemon") 1 else 0) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredTrainers = remember(searchQuery) {
        val q = PokemonDatabase.normalizeKey(searchQuery)
        if (q.isBlank()) TrainerAvatarCatalog.TRAINERS
        else TrainerAvatarCatalog.TRAINERS.filter {
            PokemonDatabase.normalizeKey(it.labelFr).contains(q) ||
                PokemonDatabase.normalizeKey(it.id).contains(q) ||
                PokemonDatabase.normalizeKey(it.regionTag).contains(q)
        }
    }

    val filteredPokemon = remember(searchQuery, pokedexIndex) {
        val q = PokemonDatabase.normalizeKey(searchQuery)
        if (q.isBlank()) {
            TrainerAvatarCatalog.FEATURED_POKEMON_AVATARS
        } else {
            val numeric = searchQuery.trim().removePrefix("#").toIntOrNull()
            pokedexIndex.asSequence()
                .filter { e ->
                    (numeric != null && e.id == numeric) ||
                        PokemonDatabase.normalizeKey(e.nameFr).contains(q) ||
                        PokemonDatabase.normalizeKey(e.nameEn).contains(q) ||
                        PokemonDatabase.normalizeKey(e.slug).contains(q)
                }
                .take(60)
                .map { e ->
                    com.example.data.PokemonAvatarOption(
                        pokemonId = e.id,
                        labelFr = e.nameFr,
                        url = TrainerAvatarCatalog.pokemonAvatarUrl(e.id)
                    )
                }
                .toList()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = BentoCardShape,
            color = colors.canvasBg,
            border = BorderStroke(1.dp, colors.hairline)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Photo de profil",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
                        color = colors.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceMuted)
                            .bounceClick(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Uber Base segmented switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PillShape)
                        .background(colors.surfaceMuted)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(0 to "Dresseurs (${TrainerAvatarCatalog.TRAINERS.size})", 1 to "Pokémon").forEach { (idx, label) ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(PillShape)
                                .background(if (active) colors.buttonPrimaryBg else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 9.dp)
                                .testTag("avatar_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) colors.buttonPrimaryFg else colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (selectedTab == 0) "Chercher Cynthia, Red, Menzi…"
                            else "Chercher Drattak, Pikachu, #445…",
                            color = colors.textMuted
                        )
                    },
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

                Spacer(Modifier.height(12.dp))

                if (selectedTab == 0) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredTrainers, key = { it.id }) { trainer ->
                            val isSelected = currentAvatarType == "trainer" && currentAvatarId == trainer.id
                            AvatarChoiceTile(
                                avatarType = "trainer",
                                avatarUrl = trainer.url,
                                label = trainer.labelFr,
                                subLabel = trainer.regionTag,
                                selected = isSelected,
                                onClick = {
                                    onSelectAvatar("trainer", trainer.id, trainer.url)
                                    onDismiss()
                                }
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredPokemon, key = { "${it.pokemonId}_${it.labelFr}" }) { mon ->
                            val isSelected = currentAvatarType == "pokemon" && currentAvatarId == mon.pokemonId.toString()
                            AvatarChoiceTile(
                                avatarType = "pokemon",
                                avatarUrl = mon.url,
                                label = mon.labelFr,
                                subLabel = "#${mon.pokemonId}",
                                selected = isSelected,
                                onClick = {
                                    onSelectAvatar("pokemon", mon.pokemonId.toString(), mon.url)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarChoiceTile(
    avatarType: String,
    avatarUrl: String,
    label: String,
    subLabel: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .bounceClick(pressedScale = 0.95f, onClick = onClick),
        shape = BentoCardShape,
        color = if (selected) colors.electricGreenSoft else colors.surfaceSubtle,
        border = if (selected) BorderStroke(1.5.dp, colors.electricGreen) else null
    ) {
        Box(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                TrainerAvatarBadge(
                    avatarType = avatarType,
                    avatarUrl = avatarUrl,
                    contentDescription = label,
                    size = 62.dp,
                    showGradientRing = selected,
                    ringWidth = 2.dp
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) colors.electricGreenOnSoft else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.textMuted,
                    maxLines = 1
                )
            }
            if (selected) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp),
                    shape = CircleShape,
                    color = colors.electricGreen
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Sélectionné",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
