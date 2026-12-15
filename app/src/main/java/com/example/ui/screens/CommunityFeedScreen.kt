package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RegulationsCatalog
import com.example.model.CommentCorrectionDraft
import com.example.model.PokedexIndexEntry
import com.example.model.PokemonType
import com.example.model.SpriteMode
import com.example.model.TeamComment
import com.example.model.TeamMember
import com.example.model.TeamPost
import com.example.model.TrainerProfile
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CommunityDataState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun CommunityFeedScreen(
    feedState: CommunityDataState<List<TeamPost>>,
    likedPostIds: Set<String>,
    currentUserId: String,
    canPublishActiveTeam: Boolean,
    spriteMode: SpriteMode = SpriteMode.OFFICIAL_ARTWORK,
    onOpenPublishSheet: () -> Unit,
    onToggleLike: (TeamPost) -> Unit,
    onOpenComments: (TeamPost) -> Unit,
    onImportTeam: (TeamPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onReportPost: (TeamPost, String) -> Unit = { _, _ -> },
    onBlockUser: (String, String) -> Unit = { _, _ -> }
) {
    val colors = PokeMetaTheme.colors
    var selectedRegFilter by remember { mutableStateOf("ALL") }

    val filterChoices = remember {
        listOf("ALL" to "Tous") + RegulationsCatalog.ALL_PRESETS
            .filterNot { it.isCustom }
            .take(5)
            .map { it.id to it.shortName }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .testTag("community_feed_screen"),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Uber-style Publish Action Row + Horizontal Filter Pills
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BentoSubCardShape)
                        .bounceClick(enabled = canPublishActiveTeam, onClick = onOpenPublishSheet)
                        .testTag("feed_btn_publish_team"),
                    shape = BentoSubCardShape,
                    color = colors.surfaceSubtle
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (canPublishActiveTeam) colors.buttonPrimaryBg else colors.surfaceMuted),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Publish,
                                contentDescription = "Publier mon équipe",
                                tint = if (canPublishActiveTeam) colors.buttonPrimaryFg else colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (canPublishActiveTeam) "Publier l'équipe active" else "Ajoutez un Pokémon pour publier",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (canPublishActiveTeam) colors.textPrimary else colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = colors.textMuted
                        )
                    }
                }

                // Format Filter Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filterChoices.forEach { (id, label) ->
                        val active = selectedRegFilter == id
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { selectedRegFilter = id },
                            shape = PillShape,
                            color = if (active) colors.textPrimary else colors.surfaceSubtle
                        ) {
                            Row(Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (id != "ALL") FormatLogo(id, Modifier.size(16.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) colors.canvasBg else colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        item { UberSectionDivider() }

        // 2. Feed Content States
        when (feedState) {
            is CommunityDataState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.electricGreen)
                    }
                }
            }

            is CommunityDataState.Error -> {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = BentoSubCardShape,
                        color = colors.criticalSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.CloudOff, contentDescription = null, tint = colors.critical)
                            Text(
                                text = feedState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.critical
                            )
                        }
                    }
                }
            }

            is CommunityDataState.Success -> {
                val filtered = if (selectedRegFilter == "ALL") {
                    feedState.data
                } else {
                    feedState.data.filter { it.regulationId == selectedRegFilter }
                }

                if (filtered.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Aucune équipe publiée",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            if (canPublishActiveTeam) {
                                UberPrimaryButton(
                                    text = "Publier mon équipe",
                                    leadingIcon = Icons.Default.Publish,
                                    onClick = onOpenPublishSheet
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { post ->
                        CommunityTeamPostCard(
                            post = post,
                            isLiked = post.id in likedPostIds,
                            isOwner = post.userId == currentUserId,
                            spriteMode = spriteMode,
                            onToggleLike = { onToggleLike(post) },
                            onOpenComments = { onOpenComments(post) },
                            onImportTeam = { onImportTeam(post) },
                            onDeletePost = { onDeletePost(post.id) },
                            onReportPost = { reason -> onReportPost(post, reason) },
                            onBlockUser = { onBlockUser(post.userId, post.authorName) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean Uber Base Community Team Post Card with Trainer/Pokémon PDP, flat 6-Pokémon showcase strip,
 * crisp Like/Comment/Import pills, and hairline rhythm.
 */
@Composable
fun CommunityTeamPostCard(
    post: TeamPost,
    isLiked: Boolean,
    isOwner: Boolean,
    spriteMode: SpriteMode = SpriteMode.OFFICIAL_ARTWORK,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onImportTeam: () -> Unit,
    onDeletePost: () -> Unit,
    onReportPost: (String) -> Unit = {},
    onBlockUser: () -> Unit = {}
) {
    val colors = PokeMetaTheme.colors
    var confirmDelete by remember { mutableStateOf(false) }
    var showModerationMenu by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var confirmBlock by remember { mutableStateOf(false) }

    val heartScale by animateFloatAsState(
        targetValue = if (isLiked) 1.16f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "likeHeartPop"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvasBg)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("community_post_${post.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Author Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TrainerAvatarBadge(
                avatarType = post.authorAvatarType,
                avatarUrl = post.authorAvatarUrl,
                contentDescription = post.authorName,
                size = 40.dp,
                showGradientRing = false
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.authorName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${post.regulationShortName} · ${formatRelativeTimestamp(post.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
            Surface(
                shape = PillShape,
                color = if (post.archetypeTag.equals("ANTI-META", ignoreCase = true)) colors.mauveSoft else colors.surfaceSubtle
            ) {
                Text(
                    text = post.archetypeTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                    color = if (post.archetypeTag.equals("ANTI-META", ignoreCase = true)) colors.mauveOnSoft else colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            if (isOwner) {
                IconButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Supprimer cette publication",
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Box {
                    IconButton(
                        onClick = { showModerationMenu = true },
                        modifier = Modifier.size(32.dp).testTag("btn_moderate_post_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options de modération",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showModerationMenu,
                        onDismissRequest = { showModerationMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Signaler la publication") },
                            onClick = {
                                showModerationMenu = false
                                showReportDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Bloquer ${post.authorName}", color = colors.critical) },
                            onClick = {
                                showModerationMenu = false
                                confirmBlock = true
                            }
                        )
                    }
                }
            }
        }

        // 2. Clean 6-Pokémon Showcase Frame
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = BentoCardShape,
            color = colors.surfaceSubtle,
            border = BorderStroke(1.dp, colors.hairline)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = PillShape,
                        color = colors.electricGreenSoft
                    ) {
                        Text(
                            text = "${post.overallScore}",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = colors.electricGreenOnSoft,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    post.pokemonIds.take(6).forEachIndexed { idx, pid ->
                        val pType = post.pokemonTypes.getOrNull(idx)?.let { PokemonType.fromString(it) } ?: PokemonType.NORMAL
                        val pName = post.pokemonNames.getOrNull(idx).orEmpty()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceCard),
                                contentAlignment = Alignment.Center
                            ) {
                                PokemonSprite(
                                    pokemonId = pid,
                                    contentDescription = pName,
                                    primaryType = pType,
                                    spriteMode = spriteMode,
                                    shiny = false,
                                    size = 42.dp
                                )
                            }
                            if (pName.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = pName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Clean Social Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(PillShape)
                        .clickable(onClick = onToggleLike)
                        .testTag("btn_like_${post.id}"),
                    shape = PillShape,
                    color = if (isLiked) colors.criticalSoft else colors.surfaceSubtle
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Retirer le J'aime" else "Aimer",
                            tint = if (isLiked) colors.critical else colors.textPrimary,
                            modifier = Modifier
                                .size(18.dp)
                                .scale(heartScale)
                        )
                        Text(
                            text = "${post.likesCount}",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                            color = if (isLiked) colors.critical else colors.textPrimary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .clip(PillShape)
                        .clickable(onClick = onOpenComments)
                        .testTag("btn_comments_${post.id}"),
                    shape = PillShape,
                    color = colors.surfaceSubtle
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Commentaires",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "${post.commentsCount}",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                            color = colors.textPrimary
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .clip(PillShape)
                    .bounceClick(onClick = onImportTeam)
                    .testTag("btn_import_post_${post.id}"),
                shape = PillShape,
                color = colors.buttonPrimaryBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = colors.buttonPrimaryFg,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Charger",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.buttonPrimaryFg
                    )
                }
            }
        }

        if (post.description.isNotBlank()) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.textPrimary)) {
                        append(post.authorName)
                        append("  ")
                    }
                    withStyle(SpanStyle(color = colors.textSecondary)) {
                        append(post.description)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SoftChipShape)
                .clickable(onClick = onOpenComments)
                .heightIn(min = 36.dp)
                .padding(vertical = 4.dp)
                .testTag("btn_open_comments_prompt_${post.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = when (post.commentsCount) {
                    0 -> "Ajouter un commentaire…"
                    1 -> "Voir 1 commentaire · Répondre"
                    else -> "Voir les ${post.commentsCount} commentaires"
                },
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }

        HorizontalDivider(color = colors.hairline, thickness = 1.dp, modifier = Modifier.padding(top = 4.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = { Text("Supprimer cette publication ?", color = colors.textPrimary) },
            text = { Text("L'équipe sera retirée du fil communautaire.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDeletePost()
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical, contentColor = Color.White)
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Annuler") }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Spam ou contenu inapproprié") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = { Text("Signaler cette publication", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(300) },
                    label = { Text("Motif du signalement") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReportDialog = false
                        onReportPost(reason)
                    },
                    shape = PillShape
                ) { Text("Signaler") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Annuler") }
            }
        )
    }

    if (confirmBlock) {
        AlertDialog(
            onDismissRequest = { confirmBlock = false },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = { Text("Bloquer ${post.authorName} ?", color = colors.textPrimary) },
            text = { Text("Toutes les publications et commentaires de cet utilisateur seront masqués de votre fil.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBlock = false
                        onBlockUser()
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical, contentColor = Color.White)
                ) { Text("Bloquer") }
            },
            dismissButton = {
                TextButton(onClick = { confirmBlock = false }) { Text("Annuler") }
            }
        )
    }
}

/**
 * Real-Time Comments Bottom Sheet with author context, reply mentions,
 * quick competitive feedback chips, and keyboard submit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: TeamPost,
    commentsState: CommunityDataState<List<TeamComment>>,
    currentUserProfile: TrainerProfile,
    currentUserId: String,
    isSending: Boolean,
    onDismiss: () -> Unit,
    onSendComment: (String, () -> Unit) -> Unit = { _, _ -> },
    onDeleteComment: (String) -> Unit,
    pokedexIndex: List<PokedexIndexEntry> = emptyList(),
    spriteMode: SpriteMode = SpriteMode.OFFICIAL_ARTWORK,
    activeTeamPokepaste: String = "",
    onSendRichComment: ((text: String, gifUrl: String, correction: CommentCorrectionDraft?, onSuccessClear: () -> Unit) -> Unit)? = null,
    onApplyCorrection: ((TeamComment) -> Unit)? = null
) {
    val colors = PokeMetaTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var commentText by remember(post.id) { mutableStateOf("") }
    var replyingToAuthor by remember(post.id) { mutableStateOf<String?>(null) }
    var attachedGifUrl by remember(post.id) { mutableStateOf("") }
    var attachedCorrection by remember(post.id) { mutableStateOf<CommentCorrectionDraft?>(null) }
    var showGifPicker by remember { mutableStateOf(false) }
    var showCorrectionDialog by remember { mutableStateOf(false) }
    var confirmDeleteComment by remember { mutableStateOf<TeamComment?>(null) }

    val loadedComments = (commentsState as? CommunityDataState.Success)?.data
    val displayCount = loadedComments?.size ?: post.commentsCount
    val quickSuggestions = remember {
        listOf("Super équipe !", "Bon speed control", "Attention à Distorsion", "Quel match-up ?")
    }

    LaunchedEffect(loadedComments?.size) {
        val count = loadedComments?.size ?: 0
        if (count > 0) {
            listState.animateScrollToItem(count - 1)
        }
    }

    fun submitComment() {
        val trimmed = commentText.trim()
        val hasAttachment = attachedGifUrl.isNotBlank() || attachedCorrection != null
        if ((trimmed.isBlank() && !hasAttachment) || isSending) return
        val replyTarget = replyingToAuthor?.trim()?.takeIf { it.isNotBlank() }
        val payload = when {
            trimmed.isBlank() -> ""
            replyTarget != null && !trimmed.startsWith("@$replyTarget") -> "@$replyTarget $trimmed"
            else -> trimmed
        }.take(500)
        val clearComposer: () -> Unit = {
            commentText = ""
            replyingToAuthor = null
            attachedGifUrl = ""
            attachedCorrection = null
        }
        if (onSendRichComment != null) {
            onSendRichComment(payload, attachedGifUrl, attachedCorrection, clearComposer)
        } else if (payload.isNotBlank()) {
            onSendComment(payload, clearComposer)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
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
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .imePadding()
                .testTag("comments_bottom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Commentaires ($displayCount)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary
                )
                Text(
                    text = "${post.title} · ${post.regulationShortName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (post.description.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = BentoSubCardShape,
                    color = colors.surfaceSubtle
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TrainerAvatarBadge(
                            avatarType = post.authorAvatarType,
                            avatarUrl = post.authorAvatarUrl,
                            contentDescription = post.authorName,
                            size = 30.dp,
                            showGradientRing = false
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.textPrimary)) {
                                    append(post.authorName)
                                    append(" · ")
                                }
                                withStyle(SpanStyle(color = colors.textSecondary)) {
                                    append(post.description)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(6.dp))
            }

            HorizontalDivider(color = colors.hairline)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (commentsState) {
                    is CommunityDataState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.electricGreen)
                        }
                    }

                    is CommunityDataState.Error -> {
                        Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                            Text(commentsState.message, color = colors.critical, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    is CommunityDataState.Success -> {
                        if (commentsState.data.isEmpty()) {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "Aucun commentaire pour le moment",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Partage ton avis sur les match-ups, les objets ou les speed tiers.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("comments_list"),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(commentsState.data, key = { it.id }) { cmt ->
                                    val canDelete = cmt.userId == currentUserId || post.userId == currentUserId
                                    val isPostAuthor = cmt.userId == post.userId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("comment_item_${cmt.id}"),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        TrainerAvatarBadge(
                                            avatarType = cmt.authorAvatarType,
                                            avatarUrl = cmt.authorAvatarUrl,
                                            contentDescription = cmt.authorName,
                                            size = 36.dp,
                                            showGradientRing = isPostAuthor,
                                            ringWidth = 1.5.dp
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = cmt.authorName,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (isPostAuthor) {
                                                    Surface(
                                                        shape = PillShape,
                                                        color = colors.electricGreenSoft
                                                    ) {
                                                        Text(
                                                            text = "Auteur",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = colors.electricGreenOnSoft,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = formatRelativeTimestamp(cmt.createdAt),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = colors.textMuted,
                                                    maxLines = 1
                                                )
                                            }

                                            if (cmt.text.isNotBlank()) {
                                                val formattedText = remember(cmt.text, colors.electricGreenOnSoft, colors.textPrimary) {
                                                    if (cmt.text.startsWith("@")) {
                                                        val splitAt = cmt.text.indexOf(' ')
                                                        if (splitAt > 1) {
                                                            buildAnnotatedString {
                                                                withStyle(
                                                                    SpanStyle(
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = colors.electricGreenOnSoft
                                                                    )
                                                                ) {
                                                                    append(cmt.text.substring(0, splitAt))
                                                                }
                                                                append(cmt.text.substring(splitAt))
                                                            }
                                                        } else {
                                                            buildAnnotatedString { append(cmt.text) }
                                                        }
                                                    } else {
                                                        buildAnnotatedString { append(cmt.text) }
                                                    }
                                                }
                                                Text(
                                                    text = formattedText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textPrimary
                                                )
                                            }

                                            if (cmt.hasGif) {
                                                Spacer(Modifier.height(4.dp))
                                                CommentGifAttachmentCard(
                                                    gifUrl = cmt.gifUrl,
                                                    commentId = cmt.id
                                                )
                                            }

                                            if (cmt.hasCorrection) {
                                                Spacer(Modifier.height(4.dp))
                                                CommentCorrectionCard(
                                                    comment = cmt,
                                                    spriteMode = spriteMode,
                                                    onApplyCorrection = onApplyCorrection?.let { cb -> { cb(cmt) } }
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    text = "Répondre",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.textSecondary,
                                                    modifier = Modifier
                                                        .clip(SoftChipShape)
                                                        .clickable {
                                                            replyingToAuthor = cmt.authorName
                                                        }
                                                        .padding(vertical = 4.dp, horizontal = 2.dp)
                                                        .testTag("btn_reply_comment_${cmt.id}")
                                                )
                                            }
                                        }
                                        if (canDelete) {
                                            IconButton(
                                                onClick = { confirmDeleteComment = cmt },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("btn_delete_comment_${cmt.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Supprimer le commentaire",
                                                    tint = colors.textMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.hairline)

            if (replyingToAuthor != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Réponse à ${replyingToAuthor}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                    IconButton(
                        onClick = { replyingToAuthor = null },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Annuler la réponse",
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else if (commentText.isEmpty() && attachedGifUrl.isBlank() && attachedCorrection == null && !isSending) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 14.dp, end = 14.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSuggestions.forEach { suggestion ->
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { commentText = suggestion },
                            shape = PillShape,
                            color = colors.surfaceSubtle
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Attached GIF & Team Correction Previews
            if (attachedGifUrl.isNotBlank() || attachedCorrection != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (attachedGifUrl.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BentoSubCardShape)
                                .background(colors.surfaceCard)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("attached_comment_gif_preview"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GifBox,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "GIF animé joint",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { attachedGifUrl = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Retirer le GIF",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    attachedCorrection?.let { corr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BentoSubCardShape)
                                .background(colors.electricGreenSoft)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("attached_comment_correction_preview"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoFixHigh,
                                contentDescription = null,
                                tint = colors.electricGreenOnSoft,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = corr.summary.ifBlank {
                                    when {
                                        corr.outName.isNotBlank() && corr.inName.isNotBlank() ->
                                            "Remplacer ${corr.outName} par ${corr.inName}"
                                        corr.inName.isNotBlank() -> "Suggérer ${corr.inName}"
                                        else -> "Correction d'équipe jointe"
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.electricGreenOnSoft,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { attachedCorrection = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Retirer la correction",
                                    tint = colors.electricGreenOnSoft,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Rich Comment Action Toolbar (GIF + Proposer une correction)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(PillShape)
                        .clickable(enabled = !isSending) { showGifPicker = true }
                        .testTag("btn_comment_attach_gif"),
                    shape = PillShape,
                    color = if (attachedGifUrl.isNotBlank()) colors.buttonPrimaryBg else colors.surfaceMuted
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GifBox,
                            contentDescription = "Joindre un GIF",
                            tint = if (attachedGifUrl.isNotBlank()) colors.buttonPrimaryFg else colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "GIF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (attachedGifUrl.isNotBlank()) colors.buttonPrimaryFg else colors.textPrimary
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(PillShape)
                        .clickable(enabled = !isSending) { showCorrectionDialog = true }
                        .testTag("btn_comment_attach_correction"),
                    shape = PillShape,
                    color = if (attachedCorrection != null) colors.electricGreen else colors.surfaceMuted
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = "Proposer une correction d'équipe",
                            tint = if (attachedCorrection != null) Color.White else colors.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Corriger l'équipe",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (attachedCorrection != null) Color.White else colors.textPrimary
                        )
                    }
                }
            }

            // Sticky Comment Input Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrainerAvatarBadge(
                        avatarType = currentUserProfile.avatarType,
                        avatarUrl = currentUserProfile.avatarUrl,
                        contentDescription = currentUserProfile.displayName,
                        size = 36.dp,
                        showGradientRing = true,
                        ringWidth = 1.5.dp
                    )
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { if (it.length <= 500) commentText = it },
                        placeholder = {
                            Text(
                                text = if (replyingToAuthor != null) "Répondre à $replyingToAuthor…" else "Ajouter un commentaire…",
                                color = colors.textMuted
                            )
                        },
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = { submitComment() }
                        ),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_comment_text")
                    )
                    val canSend = (commentText.isNotBlank() || attachedGifUrl.isNotBlank() || attachedCorrection != null) && !isSending
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .bounceClick(enabled = canSend) { submitComment() }
                            .testTag("btn_send_comment"),
                        shape = CircleShape,
                        color = if (canSend) colors.buttonPrimaryBg else colors.surfaceMuted
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.buttonPrimaryFg
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Envoyer le commentaire",
                                    tint = if (canSend) colors.buttonPrimaryFg else colors.textMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
                if (commentText.length >= 380) {
                    Text(
                        text = "${commentText.length}/500",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (commentText.length >= 480) colors.critical else colors.textMuted,
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(end = 56.dp)
                    )
                }
            }
        }
    }

    if (showGifPicker) {
        CommentGifPickerDialog(
            onDismiss = { showGifPicker = false },
            onSelectGif = { url -> attachedGifUrl = url }
        )
    }

    if (showCorrectionDialog) {
        TeamCorrectionProposalDialog(
            post = post,
            pokedexIndex = pokedexIndex,
            activeTeamPokepaste = activeTeamPokepaste,
            initialDraft = attachedCorrection,
            onDismiss = { showCorrectionDialog = false },
            onConfirm = { draft ->
                attachedCorrection = draft
                showCorrectionDialog = false
            }
        )
    }

    confirmDeleteComment?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteComment = null },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = { Text("Supprimer ce commentaire ?", color = colors.textPrimary) },
            text = { Text("Cette action retirera définitivement le commentaire.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteComment = null
                        onDeleteComment(target.id)
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical, contentColor = Color.White)
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteComment = null }) { Text("Annuler") }
            }
        )
    }
}

/**
 * Dialog to Publish the user's Active Team to the PokéMeta Community Feed.
 */
@Composable
fun PublishTeamDialog(
    initialTitle: String,
    members: List<TeamMember>,
    regulationShortName: String,
    overallScore: Int,
    spriteMode: SpriteMode,
    isPublishing: Boolean,
    onDismiss: () -> Unit,
    onPublish: (title: String, description: String, archetypeTag: String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf("") }
    var archetype by remember { mutableStateOf("META") }
    val archetypes = listOf("META", "ANTI-META", "DISTORSION", "HYPER OFFENSE", "BALANCE", "MÉTÉO")

    AlertDialog(
        onDismissRequest = { if (!isPublishing) onDismiss() },
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = {
            Column {
                Text("Publier mon équipe", color = colors.textPrimary, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "$regulationShortName · ${members.size} Pokémon · Score $overallScore",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.electricGreen
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Team Preview Sprite Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BentoSubCardShape)
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    members.take(6).forEach { m ->
                        PokemonSprite(
                            pokemonId = m.activeSpriteId,
                            contentDescription = m.species.nameFr,
                            primaryType = m.activeTypes.firstOrNull() ?: PokemonType.NORMAL,
                            spriteMode = spriteMode,
                            shiny = false,
                            size = 42.dp
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Titre de l'équipe") },
                    singleLine = true,
                    shape = BentoSubCardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_publish_title")
                )

                Text("Archétype", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    archetypes.forEach { tag ->
                        val sel = archetype == tag
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { archetype = tag },
                            shape = PillShape,
                            color = if (sel) colors.buttonPrimaryBg else colors.surfaceMuted
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) colors.buttonPrimaryFg else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 600) description = it },
                    label = { Text("Plan de jeu / Notes") },
                    placeholder = { Text("Ex : Lead Drattak + Félinferno…", color = colors.textMuted) },
                    minLines = 3,
                    maxLines = 5,
                    shape = BentoSubCardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_publish_description")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isPublishing && title.isNotBlank() && members.isNotEmpty(),
                onClick = { onPublish(title, description, archetype) },
                shape = UberButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.buttonPrimaryBg,
                    contentColor = colors.buttonPrimaryFg
                ),
                modifier = Modifier.testTag("btn_confirm_publish_team")
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.buttonPrimaryFg)
                } else {
                    Text("Publier", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isPublishing, onClick = onDismiss) {
                Text("Annuler", color = colors.textSecondary)
            }
        }
    )
}

private fun formatRelativeTimestamp(ts: Timestamp?): String {
    if (ts == null) return "À l'instant"
    val diffMs = (System.currentTimeMillis() - ts.toDate().time).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1L -> "À l'instant"
        mins < 60L -> "Il y a ${mins} min"
        hours < 24L -> "Il y a ${hours} h"
        days < 7L -> "Il y a ${days} j"
        else -> SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(ts.toDate())
    }
}
