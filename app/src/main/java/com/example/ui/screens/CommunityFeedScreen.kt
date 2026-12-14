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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RegulationsCatalog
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
    onDeletePost: (String) -> Unit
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
                            onDeletePost = { onDeletePost(post.id) }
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
    onDeletePost: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    var confirmDelete by remember { mutableStateOf(false) }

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
}

/**
 * Instagram-style Real-Time Comments Bottom Sheet.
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
    onSendComment: (String, () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Commentaires (${post.commentsCount})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary
                )
                Text(
                    text = post.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(top = 8.dp))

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
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(30.dp))
                                    Text(
                                        text = "Aucun commentaire",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(commentsState.data, key = { it.id }) { cmt ->
                                    val canDelete = cmt.userId == currentUserId || post.userId == currentUserId
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        TrainerAvatarBadge(
                                            avatarType = cmt.authorAvatarType,
                                            avatarUrl = cmt.authorAvatarUrl,
                                            contentDescription = cmt.authorName,
                                            size = 36.dp,
                                            showGradientRing = false
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = cmt.authorName,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = colors.textPrimary
                                                )
                                                Text(
                                                    text = formatRelativeTimestamp(cmt.createdAt),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = colors.textMuted
                                                )
                                            }
                                            Text(
                                                text = cmt.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textPrimary
                                            )
                                        }
                                        if (canDelete) {
                                            IconButton(
                                                onClick = { onDeleteComment(cmt.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Supprimer le commentaire",
                                                    tint = colors.textMuted,
                                                    modifier = Modifier.size(16.dp)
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

            // Sticky Instagram Comment Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    placeholder = { Text("Ajouter un commentaire…", color = colors.textMuted) },
                    singleLine = true,
                    shape = PillShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_comment_text")
                )
                val canSend = commentText.isNotBlank() && !isSending
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .bounceClick(enabled = canSend) {
                            onSendComment(commentText) { commentText = "" }
                        }
                        .testTag("btn_send_comment"),
                    shape = CircleShape,
                    color = if (canSend) colors.buttonPrimaryBg else colors.surfaceMuted
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSending) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.buttonPrimaryFg)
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
        }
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
