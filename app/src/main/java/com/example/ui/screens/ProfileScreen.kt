package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RegulationsCatalog
import com.example.data.TrainerAvatarCatalog
import com.example.model.PokedexIndexEntry
import com.example.model.SpriteMode
import com.example.model.TeamPost
import com.example.model.TrainerProfile
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CommunityDataState

@Composable
fun ProfileScreen(
    profileState: CommunityDataState<TrainerProfile>,
    feedState: CommunityDataState<List<TeamPost>>,
    likedPostIds: Set<String>,
    currentUserId: String,
    userEmail: String?,
    pokedexIndex: List<PokedexIndexEntry>,
    spriteMode: SpriteMode = SpriteMode.OFFICIAL_ARTWORK,
    isSavingProfile: Boolean,
    canPublishActiveTeam: Boolean,
    onSaveProfile: (
        displayName: String,
        trainerTitle: String,
        bio: String,
        avatarType: String,
        avatarId: String,
        avatarUrl: String,
        favoriteFormat: String,
        bannerType: String,
        bannerId: String,
        bannerUrl: String,
        onComplete: () -> Unit
    ) -> Unit,
    onOpenPublishSheet: () -> Unit,
    onToggleLike: (TeamPost) -> Unit,
    onOpenComments: (TeamPost) -> Unit,
    onImportTeam: (TeamPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showQuickAvatarPicker by remember { mutableStateOf(false) }
    var showQuickBannerPicker by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val profile = (profileState as? CommunityDataState.Success)?.data
    val allPosts = (feedState as? CommunityDataState.Success)?.data.orEmpty()
    val myPosts = remember(allPosts, currentUserId) {
        allPosts.filter { it.userId == currentUserId }
    }
    val totalLikesReceived = remember(myPosts) { myPosts.sumOf { it.likesCount } }
    val favFormatShort = remember(profile?.favoriteFormat) {
        RegulationsCatalog.findById(profile?.favoriteFormat ?: RegulationsCatalog.DEFAULT_REGULATION_ID).shortName
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .testTag("profile_screen"),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Account Header with Customizable Banner above Circular Profile Picture
        item {
            if (profileState is CommunityDataState.Loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.textPrimary)
                }
            } else if (profileState is CommunityDataState.Error) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = BentoSubCardShape,
                    color = colors.criticalSoft
                ) {
                    Text(
                        text = profileState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.critical,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else if (profile != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Stacked Banner + Overlapping Circular Avatar
                    Box(modifier = Modifier.fillMaxWidth()) {
                        ProfileBannerView(
                            bannerType = profile.bannerType,
                            bannerId = profile.bannerId,
                            bannerUrl = profile.bannerUrl,
                            height = 136.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_banner_view")
                        )

                        // Banner Edit Pill Button (top-end of banner, >= 48dp touch height via minSize)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 10.dp)
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .bounceClick { showQuickBannerPicker = true }
                                .testTag("btn_pick_banner"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = PillShape,
                                color = Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Wallpaper,
                                        contentDescription = "Changer la bannière",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Bannière",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Circular Profile Picture overlapping the bottom edge of the banner
                        Box(
                            modifier = Modifier
                                .padding(start = 16.dp, top = 92.dp)
                                .bounceClick { showQuickAvatarPicker = true }
                                .testTag("profile_avatar_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .background(colors.canvasBg)
                                    .border(3.dp, colors.canvasBg, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                TrainerAvatarBadge(
                                    avatarType = profile.avatarType,
                                    avatarUrl = profile.avatarUrl,
                                    contentDescription = "Photo de profil ${profile.displayName}",
                                    size = 80.dp,
                                    showGradientRing = false
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(26.dp),
                                shape = CircleShape,
                                color = colors.buttonPrimaryBg,
                                border = BorderStroke(2.dp, colors.canvasBg)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Changer d'avatar",
                                        tint = colors.buttonPrimaryFg,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Identity, Badges, Bio, Shortcuts & CTAs
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = PillShape,
                                    color = colors.surfaceMuted
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = profile.trainerTitle.ifBlank { favFormatShort },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = favFormatShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                                if (profile.avatarType == "pokemon_gif" || profile.avatarType == "custom_gif") {
                                    Surface(shape = PillShape, color = colors.electricGreenSoft) {
                                        Text(
                                            text = "GIF",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            ),
                                            color = colors.electricGreenOnSoft,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (profile.bio.isNotBlank()) {
                                Text(
                                    text = profile.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // 4-Tile Account Shortcut Strip (Équipes / J'aime / Avatar GIF / Bannière)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UberAccountShortcutCard(
                                icon = Icons.Default.Groups,
                                value = "${myPosts.size}",
                                label = "Équipes",
                                modifier = Modifier.weight(1f),
                                onClick = {}
                            )
                            UberAccountShortcutCard(
                                icon = Icons.Default.Favorite,
                                value = "$totalLikesReceived",
                                label = "J'aime",
                                modifier = Modifier.weight(1f),
                                onClick = {}
                            )
                            UberAccountShortcutCard(
                                icon = Icons.Default.CatchingPokemon,
                                value = "GIF",
                                label = "Avatar",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_pick_avatar_sprite"),
                                onClick = { showQuickAvatarPicker = true }
                            )
                            UberAccountShortcutCard(
                                icon = Icons.Default.Wallpaper,
                                value = "Fond",
                                label = "Bannière",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_shortcut_banner"),
                                onClick = { showQuickBannerPicker = true }
                            )
                        }

                        // Primary Publish CTA + Secondary Edit CTA
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            UberPrimaryButton(
                                text = "Publier l'équipe",
                                leadingIcon = Icons.Default.Publish,
                                enabled = canPublishActiveTeam,
                                onClick = onOpenPublishSheet,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_btn_publish_team")
                            )
                            UberSecondaryButton(
                                text = "Modifier le profil",
                                leadingIcon = Icons.Default.Edit,
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_edit_profile")
                            )
                        }

                        Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }

        item { UberSectionDivider() }

        // 2. Published Teams Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mes équipes (${myPosts.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    color = colors.textPrimary
                )
                TextButton(onClick = { showSignOutConfirm = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Déconnexion",
                        tint = colors.critical,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Déconnexion",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.critical
                    )
                }
            }
        }

        if (myPosts.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "Aucune équipe publiée",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            items(myPosts, key = { it.id }) { post ->
                CommunityTeamPostCard(
                    post = post,
                    isLiked = post.id in likedPostIds,
                    isOwner = true,
                    spriteMode = spriteMode,
                    onToggleLike = { onToggleLike(post) },
                    onOpenComments = { onOpenComments(post) },
                    onImportTeam = { onImportTeam(post) },
                    onDeletePost = { onDeletePost(post.id) }
                )
            }
        }
    }

    if (showQuickAvatarPicker && profile != null) {
        AvatarSpritePickerDialog(
            currentAvatarType = profile.avatarType,
            currentAvatarId = profile.avatarId,
            pokedexIndex = pokedexIndex,
            onDismiss = { showQuickAvatarPicker = false },
            onSelectAvatar = { type, id, url ->
                onSaveProfile(
                    profile.displayName,
                    profile.trainerTitle,
                    profile.bio,
                    type,
                    id,
                    url,
                    profile.favoriteFormat,
                    profile.bannerType,
                    profile.bannerId,
                    profile.bannerUrl
                ) {}
            }
        )
    }

    if (showQuickBannerPicker && profile != null) {
        BannerPickerDialog(
            currentBannerType = profile.bannerType,
            currentBannerId = profile.bannerId,
            currentBannerUrl = profile.bannerUrl,
            onDismiss = { showQuickBannerPicker = false },
            onSelectBanner = { bType, bId, bUrl ->
                onSaveProfile(
                    profile.displayName,
                    profile.trainerTitle,
                    profile.bio,
                    profile.avatarType,
                    profile.avatarId,
                    profile.avatarUrl,
                    profile.favoriteFormat,
                    bType,
                    bId,
                    bUrl
                ) {}
            }
        )
    }

    if (showEditProfileDialog && profile != null) {
        EditTrainerProfileDialog(
            initialProfile = profile,
            pokedexIndex = pokedexIndex,
            isSaving = isSavingProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, title, bio, avType, avId, avUrl, format, bType, bId, bUrl ->
                onSaveProfile(name, title, bio, avType, avId, avUrl, format, bType, bId, bUrl) {
                    showEditProfileDialog = false
                }
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = { Text("Se déconnecter ?", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
            text = {
                Text(
                    "Vos équipes publiées restent liées à votre compte Google.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    shape = UberButtonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.critical, contentColor = Color.White),
                    modifier = Modifier.testTag("btn_confirm_sign_out")
                ) {
                    Text("Déconnexion", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text("Annuler", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun UberAccountShortcutCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = modifier
            .clip(BentoCardShape)
            .bounceClick(onClick = onClick),
        shape = BentoCardShape,
        color = colors.surfaceSubtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MonoStatStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditTrainerProfileDialog(
    initialProfile: TrainerProfile,
    pokedexIndex: List<PokedexIndexEntry>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String, String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var displayName by remember(initialProfile) { mutableStateOf(initialProfile.displayName) }
    var trainerTitle by remember(initialProfile) { mutableStateOf(initialProfile.trainerTitle) }
    var bio by remember(initialProfile) { mutableStateOf(initialProfile.bio) }
    var avatarType by remember(initialProfile) { mutableStateOf(initialProfile.avatarType) }
    var avatarId by remember(initialProfile) { mutableStateOf(initialProfile.avatarId) }
    var avatarUrl by remember(initialProfile) { mutableStateOf(initialProfile.avatarUrl) }
    var favoriteFormat by remember(initialProfile) { mutableStateOf(initialProfile.favoriteFormat) }
    var bannerType by remember(initialProfile) { mutableStateOf(initialProfile.bannerType) }
    var bannerId by remember(initialProfile) { mutableStateOf(initialProfile.bannerId) }
    var bannerUrl by remember(initialProfile) { mutableStateOf(initialProfile.bannerUrl) }
    var openAvatarPicker by remember { mutableStateOf(false) }
    var openBannerPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = colors.surfaceCard,
        shape = BentoCardShape,
        title = { Text("Modifier le profil", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Banner selector preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BentoSubCardShape)
                        .background(colors.surfaceSubtle)
                        .clickable { openBannerPicker = true }
                        .testTag("edit_profile_banner_row")
                ) {
                    ProfileBannerView(
                        bannerType = bannerType,
                        bannerId = bannerId,
                        bannerUrl = bannerUrl,
                        height = 68.dp,
                        shape = BentoSubCardShape
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bannière du profil",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = when (TrainerAvatarCatalog.normalizeBannerType(bannerType)) {
                                    "pokemon_gif" -> "GIF Pokémon animé · Changer"
                                    "custom_gif" -> "GIF personnalisé · Changer"
                                    else -> "${TrainerAvatarCatalog.findBannerPreset(bannerId).labelFr} · Changer"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.textMuted)
                    }
                }

                // Avatar selector preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BentoSubCardShape)
                        .background(colors.surfaceSubtle)
                        .clickable { openAvatarPicker = true }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TrainerAvatarBadge(
                        avatarType = avatarType,
                        avatarUrl = avatarUrl,
                        contentDescription = "Aperçu PDP",
                        size = 56.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Photo de profil",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = when (TrainerAvatarCatalog.normalizeAvatarType(avatarType)) {
                                "pokemon" -> "Sprite Pokémon · Changer"
                                "pokemon_gif" -> "GIF Pokémon animé · Changer"
                                "custom_gif" -> "GIF personnalisé · Changer"
                                else -> "Sprite Dresseur · Changer"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.textMuted)
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 40) displayName = it },
                    label = { Text("Pseudo") },
                    singleLine = true,
                    shape = BentoSubCardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_profile_display_name")
                )

                Text("Titre", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TrainerAvatarCatalog.TRAINER_TITLES.forEach { t ->
                        val sel = trainerTitle == t
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { trainerTitle = t },
                            shape = PillShape,
                            color = if (sel) colors.buttonPrimaryBg else colors.surfaceMuted
                        ) {
                            Text(
                                text = t,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (sel) colors.buttonPrimaryFg else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 240) bio = it },
                    label = { Text("Bio (optionnel)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = BentoSubCardShape,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Format favori", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RegulationsCatalog.ALL_PRESETS.filterNot { it.isCustom }.forEach { reg ->
                        val sel = favoriteFormat == reg.id
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { favoriteFormat = reg.id },
                            shape = PillShape,
                            color = if (sel) colors.buttonPrimaryBg else colors.surfaceMuted
                        ) {
                            Row(
                                Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                FormatLogo(reg.id, Modifier.size(16.dp))
                                Text(
                                    text = reg.shortName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (sel) colors.buttonPrimaryFg else colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving && displayName.isNotBlank(),
                onClick = {
                    onSave(
                        displayName,
                        trainerTitle,
                        bio,
                        avatarType,
                        avatarId,
                        avatarUrl,
                        favoriteFormat,
                        bannerType,
                        bannerId,
                        bannerUrl
                    )
                },
                shape = UberButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.buttonPrimaryBg,
                    contentColor = colors.buttonPrimaryFg
                ),
                modifier = Modifier.testTag("btn_save_profile")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.buttonPrimaryFg)
                } else {
                    Text("Enregistrer", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Annuler", color = colors.textSecondary)
            }
        }
    )

    if (openAvatarPicker) {
        AvatarSpritePickerDialog(
            currentAvatarType = avatarType,
            currentAvatarId = avatarId,
            pokedexIndex = pokedexIndex,
            onDismiss = { openAvatarPicker = false },
            onSelectAvatar = { type, id, url ->
                avatarType = type
                avatarId = id
                avatarUrl = url
            }
        )
    }

    if (openBannerPicker) {
        BannerPickerDialog(
            currentBannerType = bannerType,
            currentBannerId = bannerId,
            currentBannerUrl = bannerUrl,
            onDismiss = { openBannerPicker = false },
            onSelectBanner = { bType, bId, bUrl ->
                bannerType = bType
                bannerId = bId
                bannerUrl = bUrl
            }
        )
    }
}
