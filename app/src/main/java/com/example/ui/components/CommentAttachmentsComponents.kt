package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.PokemonDatabase
import com.example.data.TrainerAvatarCatalog
import com.example.model.CommentCorrectionDraft
import com.example.model.PokedexIndexEntry
import com.example.model.PokemonType
import com.example.model.SpriteMode
import com.example.model.TeamComment
import com.example.model.TeamPost
import com.example.ui.theme.*
import com.example.utils.ExternalGifResolver
import com.example.utils.GifResolveResult
import kotlinx.coroutines.launch

/**
 * Inline animated GIF card rendered inside a community comment.
 */
@Composable
fun CommentGifAttachmentCard(
    gifUrl: String,
    commentId: String,
    modifier: Modifier = Modifier
) {
    val colors = PokeMetaTheme.colors
    val context = LocalContext.current
    val safeUrl = remember(gifUrl) {
        ExternalGifResolver.normalizeDirectCandidate(gifUrl)
            ?: TrainerAvatarCatalog.validateCustomHttpsGifUrl(gifUrl)
            ?: return@remember ""
    }
    if (safeUrl.isBlank()) return
    val isShowdownSprite = remember(safeUrl) { safeUrl.contains("play.pokemonshowdown.com/sprites/ani/") }

    Surface(
        modifier = modifier
            .widthIn(max = 220.dp)
            .height(if (isShowdownSprite) 118.dp else 138.dp)
            .testTag("comment_gif_$commentId"),
        shape = BentoSubCardShape,
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.hairline)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(safeUrl)
                    .crossfade(160)
                    .build(),
                contentDescription = "GIF joint au commentaire",
                contentScale = if (isShowdownSprite) ContentScale.Fit else ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isShowdownSprite) 8.dp else 0.dp),
                loading = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "GIF…",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textMuted
                        )
                    }
                },
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "GIF indisponible",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
                shape = PillShape,
                color = Color.Black.copy(alpha = 0.62f)
            ) {
                Text(
                    text = "GIF",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Structured Team Correction Proposal card rendered inside a community comment.
 */
@Composable
fun CommentCorrectionCard(
    comment: TeamComment,
    spriteMode: SpriteMode,
    onApplyCorrection: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = PokeMetaTheme.colors
    if (!comment.hasCorrection) return
    val canApply = onApplyCorrection != null && (
        comment.correctionPokepaste.isNotBlank() ||
            comment.correctionInId > 0 ||
            comment.correctionInName.isNotBlank()
        )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("comment_correction_${comment.id}"),
        shape = BentoSubCardShape,
        color = colors.electricGreenSoft,
        border = BorderStroke(1.dp, colors.electricGreen.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoFixHigh,
                    contentDescription = null,
                    tint = colors.electricGreenOnSoft,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "PROPOSITION DE CORRECTION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = colors.electricGreenOnSoft,
                    modifier = Modifier.weight(1f)
                )
                if (comment.correctionPokepaste.isNotBlank()) {
                    Surface(
                        shape = PillShape,
                        color = colors.surfaceCard.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "Poképaste",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (comment.correctionOutName.isNotBlank() || comment.correctionInName.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceCard.copy(alpha = 0.85f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (comment.correctionOutName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            if (comment.correctionOutId > 0) {
                                PokemonSprite(
                                    pokemonId = comment.correctionOutId,
                                    contentDescription = comment.correctionOutName,
                                    primaryType = PokemonType.NORMAL,
                                    spriteMode = spriteMode,
                                    shiny = false,
                                    size = 34.dp
                                )
                            }
                            Text(
                                text = comment.correctionOutName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "remplacé par",
                            tint = colors.electricGreenOnSoft,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (comment.correctionInName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (comment.correctionInId > 0) {
                                PokemonSprite(
                                    pokemonId = comment.correctionInId,
                                    contentDescription = comment.correctionInName,
                                    primaryType = PokemonType.NORMAL,
                                    spriteMode = spriteMode,
                                    shiny = false,
                                    size = 36.dp
                                )
                            }
                            Text(
                                text = comment.correctionInName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (comment.correctionSummary.isNotBlank()) {
                Text(
                    text = comment.correctionSummary,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
            }

            if (canApply) {
                Button(
                    onClick = { onApplyCorrection.invoke() },
                    shape = UberButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.buttonPrimaryBg,
                        contentColor = colors.buttonPrimaryFg
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .testTag("btn_apply_comment_correction_${comment.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (comment.correctionPokepaste.isNotBlank()) {
                            "Tester cette équipe corrigée"
                        } else {
                            "Tester ce remplacement"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

/**
 * Dialog to pick an animated Pokémon reaction GIF or paste a custom HTTPS GIF URL for a comment.
 */
@Composable
fun CommentGifPickerDialog(
    onDismiss: () -> Unit,
    onSelectGif: (String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var customGifUrl by remember { mutableStateOf("") }
    var isResolvingUrl by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf<String?>(null) }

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
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.80f),
            shape = BentoCardShape,
            color = colors.canvasBg,
            border = BorderStroke(1.dp, colors.hairline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ajouter un GIF",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
                        color = colors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceMuted),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Custom external GIF URL bar (supports direct .gif, Tenor, Giphy, Imgur, etc.)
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
                            Icon(Icons.Default.Link, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Coller un lien GIF (Tenor, Giphy, Imgur ou .gif)",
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
                                    urlError = null
                                },
                                enabled = !isResolvingUrl,
                                placeholder = {
                                    Text("https://tenor.com/view/… ou .gif", color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                singleLine = true,
                                shape = BentoSubCardShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_comment_custom_gif_url")
                            )
                            Button(
                                onClick = {
                                    if (isResolvingUrl) return@Button
                                    isResolvingUrl = true
                                    urlError = null
                                    coroutineScope.launch {
                                        when (val result = ExternalGifResolver.resolve(customGifUrl)) {
                                            is GifResolveResult.Success -> {
                                                isResolvingUrl = false
                                                onSelectGif(result.directUrl)
                                                onDismiss()
                                            }
                                            is GifResolveResult.Error -> {
                                                isResolvingUrl = false
                                                urlError = result.messageFr
                                            }
                                        }
                                    }
                                },
                                enabled = !isResolvingUrl && customGifUrl.isNotBlank(),
                                shape = UberButtonShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.buttonPrimaryBg,
                                    contentColor = colors.buttonPrimaryFg
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_apply_comment_custom_gif")
                            ) {
                                if (isResolvingUrl) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.buttonPrimaryFg
                                    )
                                } else {
                                    Text("Joindre", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                        if (urlError != null) {
                            Text(urlError!!, style = MaterialTheme.typography.labelSmall, color = colors.critical)
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Rechercher un Pokémon animé…", color = colors.textMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.textPrimary) },
                    singleLine = true,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredGifs, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BentoCardShape)
                                .bounceClick(pressedScale = 0.95f) {
                                    onSelectGif(item.url)
                                    onDismiss()
                                }
                                .testTag("comment_gif_pick_${item.id}"),
                            shape = BentoCardShape,
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.hairline)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TrainerAvatarBadge(
                                    avatarType = "pokemon_gif",
                                    avatarUrl = item.url,
                                    contentDescription = item.labelFr,
                                    size = 58.dp
                                )
                                Text(
                                    text = item.labelFr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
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
 * Dialog to compose a structured Team Correction Proposal inside a comment.
 */
@Composable
fun TeamCorrectionProposalDialog(
    post: TeamPost,
    pokedexIndex: List<PokedexIndexEntry>,
    activeTeamPokepaste: String,
    initialDraft: CommentCorrectionDraft?,
    onDismiss: () -> Unit,
    onConfirm: (CommentCorrectionDraft) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var selectedOutName by remember(initialDraft) { mutableStateOf(initialDraft?.outName.orEmpty()) }
    var selectedOutId by remember(initialDraft) { mutableIntStateOf(initialDraft?.outId ?: 0) }
    var selectedInName by remember(initialDraft) { mutableStateOf(initialDraft?.inName.orEmpty()) }
    var selectedInId by remember(initialDraft) { mutableIntStateOf(initialDraft?.inId ?: 0) }
    var summary by remember(initialDraft) { mutableStateOf(initialDraft?.summary.orEmpty()) }
    var pokepaste by remember(initialDraft) { mutableStateOf(initialDraft?.pokepaste.orEmpty()) }
    var searchInQuery by remember { mutableStateOf("") }

    fun autoFillSummaryIfNeeded(outN: String, inN: String) {
        val trimmed = summary.trim()
        val isAutoLike = trimmed.isEmpty() || trimmed.startsWith("Remplacer ") || trimmed.startsWith("Ajouter ")
        if (isAutoLike) {
            summary = when {
                outN.isNotBlank() && inN.isNotBlank() -> "Remplacer $outN par $inN"
                inN.isNotBlank() -> "Ajouter $inN à l'équipe"
                else -> summary
            }.take(160)
        }
    }

    val candidateReplacements = remember(searchInQuery, pokedexIndex) {
        val q = PokemonDatabase.normalizeKey(searchInQuery)
        if (q.isBlank()) {
            val priorityIds = listOf(727, 812, 987, 1000, 892, 373, 445, 730, 149, 485)
            val featured = TrainerAvatarCatalog.FEATURED_POKEMON_AVATARS
            val ordered = priorityIds.mapNotNull { pid -> featured.firstOrNull { it.pokemonId == pid } } +
                featured.filterNot { it.pokemonId in priorityIds }
            ordered.take(18).map { it.pokemonId to it.labelFr }
        } else {
            val numeric = searchInQuery.trim().removePrefix("#").toIntOrNull()
            val fromIndex = pokedexIndex.asSequence()
                .filter { e ->
                    (numeric != null && e.id == numeric) ||
                        PokemonDatabase.normalizeKey(e.nameFr).contains(q) ||
                        PokemonDatabase.normalizeKey(e.nameEn).contains(q) ||
                        PokemonDatabase.normalizeKey(e.slug).contains(q)
                }
                .take(24)
                .map { it.id to it.nameFr }
                .toList()
            if (fromIndex.isNotEmpty()) fromIndex
            else TrainerAvatarCatalog.FEATURED_POKEMON_AVATARS
                .filter { PokemonDatabase.normalizeKey(it.labelFr).contains(q) }
                .map { it.pokemonId to it.labelFr }
        }
    }

    val currentDraft = CommentCorrectionDraft(
        summary = summary.trim(),
        outName = selectedOutName.trim(),
        outId = selectedOutId,
        inName = selectedInName.trim(),
        inId = selectedInId,
        pokepaste = pokepaste.trim()
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = BentoCardShape,
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = colors.electricGreen)
                        Text(
                            text = "Proposer une correction",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.textPrimary
                        )
                    }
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

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (post.pokemonNames.isNotEmpty()) {
                        Text(
                            text = "1. Pokémon à remplacer (optionnel)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val generalSelected = selectedOutName.isBlank()
                            Surface(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .clickable {
                                        selectedOutName = ""
                                        selectedOutId = 0
                                    }
                                    .testTag("correction_out_general"),
                                shape = PillShape,
                                color = if (generalSelected) colors.buttonPrimaryBg else colors.surfaceMuted
                            ) {
                                Text(
                                    text = "Ajustement général",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (generalSelected) colors.buttonPrimaryFg else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                            post.pokemonNames.forEachIndexed { idx, name ->
                                val id = post.pokemonIds.getOrElse(idx) { 0 }
                                val selected = selectedOutName == name && selectedOutId == id
                                Surface(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .clickable {
                                            selectedOutName = name
                                            selectedOutId = id
                                            autoFillSummaryIfNeeded(name, selectedInName)
                                        }
                                        .testTag("correction_out_slot_$idx"),
                                    shape = PillShape,
                                    color = if (selected) colors.buttonPrimaryBg else colors.surfaceMuted
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) colors.buttonPrimaryFg else colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "2. Pokémon suggéré (optionnel)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    OutlinedTextField(
                        value = searchInQuery,
                        onValueChange = { searchInQuery = it },
                        placeholder = { Text("Chercher Félinferno, Flotte-Mèche…", color = colors.textMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = BentoSubCardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_correction_search_pokemon")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        candidateReplacements.forEach { (id, nameFr) ->
                            val selected = selectedInId == id && selectedInName == nameFr
                            Surface(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .clickable {
                                        if (selected) {
                                            selectedInId = 0
                                            selectedInName = ""
                                        } else {
                                            selectedInId = id
                                            selectedInName = nameFr
                                            autoFillSummaryIfNeeded(selectedOutName, nameFr)
                                        }
                                    }
                                    .testTag("correction_in_pick_$id"),
                                shape = PillShape,
                                color = if (selected) colors.electricGreen else colors.surfaceMuted
                            ) {
                                Text(
                                    text = nameFr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = summary,
                        onValueChange = { if (it.length <= 160) summary = it },
                        label = { Text("Résumé de la correction") },
                        placeholder = { Text("Ex : Remplacer Carchacrok par Félinferno (Intimidation)", color = colors.textMuted) },
                        maxLines = 2,
                        shape = BentoSubCardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_correction_summary")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Poképaste corrigé (optionnel)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        if (activeTeamPokepaste.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    pokepaste = activeTeamPokepaste.take(6000)
                                    if (summary.isBlank()) {
                                        summary = "Variante d'équipe proposée"
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("btn_correction_use_active_team")
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mon équipe", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = pokepaste,
                        onValueChange = { if (it.length <= 6000) pokepaste = it },
                        placeholder = { Text("Coller un Poképaste Showdown pour test en 1 tap…", color = colors.textMuted) },
                        minLines = 2,
                        maxLines = 4,
                        shape = BentoSubCardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_correction_pokepaste")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Annuler", color = colors.textSecondary)
                    }
                    Button(
                        enabled = currentDraft.isNotEmpty,
                        onClick = { onConfirm(currentDraft) },
                        shape = UberButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.buttonPrimaryBg,
                            contentColor = colors.buttonPrimaryFg
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_confirm_correction_proposal")
                    ) {
                        Text("Joindre la correction", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
