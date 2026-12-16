package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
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
import com.example.data.PokemonAvatarOption
import com.example.data.PokemonDatabase
import com.example.data.TrainerAvatarCatalog
import com.example.model.PokedexIndexEntry
import com.example.ui.theme.*
import com.example.utils.ExternalGifResolver
import com.example.utils.GifResolveResult
import kotlinx.coroutines.launch

/**
 * Circular Trainer, Pokémon, or Animated GIF Avatar (PDP).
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
    val normalizedType = TrainerAvatarCatalog.normalizeAvatarType(avatarType)
    val isTrainer = normalizedType == "trainer"
    val isCustomGif = normalizedType == "custom_gif"
    val safeUrl = remember(normalizedType, avatarUrl) {
        val normalized = if (isCustomGif) ExternalGifResolver.normalizeDirectCandidate(avatarUrl) ?: avatarUrl else avatarUrl
        TrainerAvatarCatalog.trustedAvatarUrl(normalizedType, normalized)
    }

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
            contentScale = if (isCustomGif) ContentScale.Crop else ContentScale.Fit,
            filterQuality = if (isTrainer) FilterQuality.None else FilterQuality.High,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isCustomGif) 0.dp else if (isTrainer) 1.dp else 2.dp),
            loading = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (normalizedType) {
                            "trainer" -> Icons.Default.Person
                            "pokemon_gif", "custom_gif" -> Icons.Default.AutoAwesome
                            else -> Icons.Default.CatchingPokemon
                        },
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(size * 0.46f)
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
 * Customizable Profile Banner displayed above the Trainer avatar.
 * Supports curated atmospheric gradient themes, animated Pokémon GIF banners,
 * and custom validated HTTPS GIF/image banner URLs.
 */
@Composable
fun ProfileBannerView(
    bannerType: String,
    bannerId: String,
    bannerUrl: String,
    modifier: Modifier = Modifier,
    height: Dp = 136.dp,
    shape: Shape = RectangleShape
) {
    val context = LocalContext.current
    val normalizedType = TrainerAvatarCatalog.normalizeBannerType(bannerType)
    val preset = remember(bannerId) { TrainerAvatarCatalog.findBannerPreset(bannerId) }
    val gifOption = remember(bannerId) { TrainerAvatarCatalog.findGifBanner(bannerId) }
    val safeUrl = remember(normalizedType, bannerUrl) {
        val normalized = if (normalizedType == "custom_gif") {
            ExternalGifResolver.normalizeDirectCandidate(bannerUrl) ?: bannerUrl
        } else bannerUrl
        TrainerAvatarCatalog.trustedBannerUrl(normalizedType, normalized)
    }

    val startColor = when (normalizedType) {
        "pokemon_gif" -> Color(gifOption?.backdropStartArgb ?: preset.startArgb)
        "custom_gif" -> Color(0xFF111827)
        else -> Color(preset.startArgb)
    }
    val endColor = when (normalizedType) {
        "pokemon_gif" -> Color(gifOption?.backdropEndArgb ?: preset.endArgb)
        "custom_gif" -> Color(0xFF1F2937)
        else -> Color(preset.endArgb)
    }
    val accentColor = Color(preset.accentArgb)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(startColor, endColor)
                )
            )
    ) {
        // Subtle geometric arena texture (always visible on presets and behind GIF sprites)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = accentColor.copy(alpha = 0.14f),
                radius = h * 0.95f,
                center = Offset(w * 0.86f, h * 0.22f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = h * 0.55f,
                center = Offset(w * 0.14f, h * 0.85f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.09f),
                start = Offset(0f, h * 0.72f),
                end = Offset(w, h * 0.18f),
                strokeWidth = 2f
            )
        }

        if (normalizedType == "custom_gif" && safeUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(safeUrl)
                    .crossfade(180)
                    .build(),
                contentDescription = "Bannière personnalisée",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {},
                error = {}
            )
            // Soft bottom scrim so avatar border & top button stay legible
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.18f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.35f)
                            )
                        )
                    )
            )
        } else if (normalizedType == "pokemon_gif" && safeUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(safeUrl)
                    .crossfade(180)
                    .build(),
                contentDescription = gifOption?.labelFr ?: "Bannière GIF animée",
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 22.dp, top = 10.dp, bottom = 10.dp)
                    .size(height * 0.84f),
                loading = {},
                error = {}
            )
        }
    }
}

/**
 * Modal Picker allowing users to choose an official Trainer sprite, a Pokémon sprite,
 * an animated Pokémon GIF, or a custom HTTPS GIF URL as their profile picture (PDP).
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
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by remember {
        mutableIntStateOf(
            when (TrainerAvatarCatalog.normalizeAvatarType(currentAvatarType)) {
                "pokemon" -> 1
                "pokemon_gif", "custom_gif" -> 2
                else -> 0
            }
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var customGifUrl by remember { mutableStateOf("") }
    var isResolvingCustomUrl by remember { mutableStateOf(false) }
    var customUrlError by remember { mutableStateOf<String?>(null) }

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
                    PokemonAvatarOption(
                        pokemonId = e.id,
                        labelFr = e.nameFr,
                        url = TrainerAvatarCatalog.pokemonAvatarUrl(e.id)
                    )
                }
                .toList()
        }
    }

    val filteredGifs = remember(searchQuery) {
        val q = PokemonDatabase.normalizeKey(searchQuery)
        if (q.isBlank()) TrainerAvatarCatalog.CURATED_POKEMON_GIF_AVATARS
        else TrainerAvatarCatalog.CURATED_POKEMON_GIF_AVATARS.filter {
            PokemonDatabase.normalizeKey(it.labelFr).contains(q) ||
                PokemonDatabase.normalizeKey(it.id).contains(q)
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceMuted)
                            .bounceClick(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 3-Tab Segmented Switcher: Dresseurs / Pokémon / GIFs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PillShape)
                        .background(colors.surfaceMuted)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        0 to "Dresseurs",
                        1 to "Pokémon",
                        2 to "GIFs"
                    ).forEach { (idx, label) ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(PillShape)
                                .background(if (active) colors.buttonPrimaryBg else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 8.dp)
                                .testTag("avatar_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) colors.buttonPrimaryFg else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (selectedTab == 2) {
                    // Custom HTTPS GIF URL bar
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = BentoSubCardShape,
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.hairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Lien GIF personnalisé (HTTPS)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customGifUrl,
                                    onValueChange = {
                                        customGifUrl = it
                                        customUrlError = null
                                    },
                                    enabled = !isResolvingCustomUrl,
                                    placeholder = {
                                        Text(
                                            "https://tenor.com/view/… ou .gif",
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    shape = BentoSubCardShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_custom_avatar_gif_url"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.textPrimary,
                                        unfocusedBorderColor = colors.hairline,
                                        focusedContainerColor = colors.surfaceCard,
                                        unfocusedContainerColor = colors.surfaceCard,
                                        focusedTextColor = colors.textPrimary,
                                        unfocusedTextColor = colors.textPrimary
                                    )
                                )
                                Button(
                                    onClick = {
                                        if (isResolvingCustomUrl) return@Button
                                        isResolvingCustomUrl = true
                                        customUrlError = null
                                        coroutineScope.launch {
                                            when (val result = ExternalGifResolver.resolve(customGifUrl)) {
                                                is GifResolveResult.Success -> {
                                                    isResolvingCustomUrl = false
                                                    onSelectAvatar("custom_gif", "custom", result.directUrl)
                                                    onDismiss()
                                                }
                                                is GifResolveResult.Error -> {
                                                    isResolvingCustomUrl = false
                                                    customUrlError = result.messageFr
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isResolvingCustomUrl && customGifUrl.isNotBlank(),
                                    shape = UberButtonShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.buttonPrimaryBg,
                                        contentColor = colors.buttonPrimaryFg
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_apply_custom_avatar_gif")
                                ) {
                                    if (isResolvingCustomUrl) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.buttonPrimaryFg
                                        )
                                    } else {
                                        Text("Appliquer", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                            if (customUrlError != null) {
                                Text(
                                    text = customUrlError!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.critical
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            when (selectedTab) {
                                0 -> "Chercher Cynthia, Red, Menzi…"
                                1 -> "Chercher Drattak, Pikachu, #445…"
                                else -> "Chercher un GIF animé (Drattak, Miraidon…)"
                            },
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

                when (selectedTab) {
                    0 -> {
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
                    }
                    1 -> {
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
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredGifs, key = { it.id }) { gifMon ->
                                val isSelected = currentAvatarType == "pokemon_gif" && currentAvatarId == gifMon.id
                                AvatarChoiceTile(
                                    avatarType = "pokemon_gif",
                                    avatarUrl = gifMon.url,
                                    label = gifMon.labelFr,
                                    subLabel = "GIF animé",
                                    selected = isSelected,
                                    modifier = Modifier.testTag("avatar_gif_${gifMon.id}"),
                                    onClick = {
                                        onSelectAvatar("pokemon_gif", gifMon.id, gifMon.url)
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
}

/**
 * Modal Picker allowing users to choose a stylized gradient Banner theme,
 * an animated Pokémon GIF banner, or a custom HTTPS GIF/image banner URL.
 */
@Composable
fun BannerPickerDialog(
    currentBannerType: String,
    currentBannerId: String,
    currentBannerUrl: String,
    onDismiss: () -> Unit,
    onSelectBanner: (bannerType: String, bannerId: String, bannerUrl: String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    val coroutineScope = rememberCoroutineScope()
    val normalizedCurrent = TrainerAvatarCatalog.normalizeBannerType(currentBannerType)
    var selectedTab by remember {
        mutableIntStateOf(if (normalizedCurrent == "preset") 0 else 1)
    }
    var customBannerUrl by remember {
        mutableStateOf(if (normalizedCurrent == "custom_gif") currentBannerUrl else "")
    }
    var isResolvingBannerUrl by remember { mutableStateOf(false) }
    var customUrlError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f),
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
                        text = "Bannière du profil",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
                        color = colors.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceMuted)
                            .bounceClick(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Current Banner Live Preview
                ProfileBannerView(
                    bannerType = currentBannerType,
                    bannerId = currentBannerId,
                    bannerUrl = currentBannerUrl,
                    height = 88.dp,
                    shape = BentoSubCardShape
                )

                Spacer(Modifier.height(12.dp))

                // 2-Tab Segmented Switcher: Thèmes / GIFs animés
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PillShape)
                        .background(colors.surfaceMuted)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        0 to "Thèmes",
                        1 to "GIFs animés"
                    ).forEach { (idx, label) ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(PillShape)
                                .background(if (active) colors.buttonPrimaryBg else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 8.dp)
                                .testTag("banner_tab_$idx"),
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

                Spacer(Modifier.height(12.dp))

                if (selectedTab == 0) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(TrainerAvatarCatalog.PRESET_BANNERS, key = { it.id }) { preset ->
                            val selected = normalizedCurrent == "preset" && currentBannerId == preset.id
                            BannerChoiceCard(
                                bannerType = "preset",
                                bannerId = preset.id,
                                bannerUrl = "",
                                title = preset.labelFr,
                                subtitle = preset.subtitleFr,
                                selected = selected,
                                modifier = Modifier.testTag("banner_preset_${preset.id}"),
                                onClick = {
                                    onSelectBanner("preset", preset.id, "")
                                    onDismiss()
                                }
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = BentoSubCardShape,
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.hairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "URL de bannière GIF / Image (HTTPS)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customBannerUrl,
                                    onValueChange = {
                                        customBannerUrl = it
                                        customUrlError = null
                                    },
                                    enabled = !isResolvingBannerUrl,
                                    placeholder = {
                                        Text(
                                            "https://tenor.com/view/… ou .gif",
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    shape = BentoSubCardShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_custom_banner_url"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.textPrimary,
                                        unfocusedBorderColor = colors.hairline,
                                        focusedContainerColor = colors.surfaceCard,
                                        unfocusedContainerColor = colors.surfaceCard,
                                        focusedTextColor = colors.textPrimary,
                                        unfocusedTextColor = colors.textPrimary
                                    )
                                )
                                Button(
                                    onClick = {
                                        if (isResolvingBannerUrl) return@Button
                                        isResolvingBannerUrl = true
                                        customUrlError = null
                                        coroutineScope.launch {
                                            when (val result = ExternalGifResolver.resolve(customBannerUrl)) {
                                                is GifResolveResult.Success -> {
                                                    isResolvingBannerUrl = false
                                                    onSelectBanner("custom_gif", "custom", result.directUrl)
                                                    onDismiss()
                                                }
                                                is GifResolveResult.Error -> {
                                                    isResolvingBannerUrl = false
                                                    customUrlError = result.messageFr
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isResolvingBannerUrl && customBannerUrl.isNotBlank(),
                                    shape = UberButtonShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.buttonPrimaryBg,
                                        contentColor = colors.buttonPrimaryFg
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_apply_custom_banner_url")
                                ) {
                                    if (isResolvingBannerUrl) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.buttonPrimaryFg
                                        )
                                    } else {
                                        Text("Appliquer", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                            if (customUrlError != null) {
                                Text(
                                    text = customUrlError!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.critical
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(TrainerAvatarCatalog.CURATED_GIF_BANNERS, key = { it.id }) { item ->
                            val selected = normalizedCurrent == "pokemon_gif" && currentBannerId == item.id
                            BannerChoiceCard(
                                bannerType = "pokemon_gif",
                                bannerId = item.id,
                                bannerUrl = item.url,
                                title = item.labelFr,
                                subtitle = "${item.tagFr} · GIF",
                                selected = selected,
                                modifier = Modifier.testTag("banner_gif_${item.id}"),
                                onClick = {
                                    onSelectBanner("pokemon_gif", item.id, item.url)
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
private fun BannerChoiceCard(
    bannerType: String,
    bannerId: String,
    bannerUrl: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .bounceClick(pressedScale = 0.96f, onClick = onClick),
        shape = BentoCardShape,
        color = if (selected) colors.electricGreenSoft else colors.surfaceSubtle,
        border = if (selected) BorderStroke(1.5.dp, colors.electricGreen) else BorderStroke(1.dp, colors.hairline)
    ) {
        Column {
            Box {
                ProfileBannerView(
                    bannerType = bannerType,
                    bannerId = bannerId,
                    bannerUrl = bannerUrl,
                    height = 68.dp,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                )
                if (selected) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp),
                        shape = CircleShape,
                        color = colors.electricGreen
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Sélectionné",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) colors.electricGreenOnSoft else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = modifier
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
