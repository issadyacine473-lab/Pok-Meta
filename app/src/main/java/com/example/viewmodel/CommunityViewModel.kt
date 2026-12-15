package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommunityRepository
import com.example.data.RegulationRuleset
import com.example.data.TrainerAvatarCatalog
import com.example.engine.ShowdownParser
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.CommentCorrectionDraft
import com.example.model.TeamComment
import com.example.model.TeamMember
import com.example.model.TeamPost
import com.example.model.TrainerProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface CommunityDataState<out T> {
    data object Loading : CommunityDataState<Nothing>
    data class Success<T>(val data: T) : CommunityDataState<T>
    data class Error(val message: String) : CommunityDataState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class CommunityViewModel(
    private val repository: CommunityRepository,
    val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _selectedCommentsPost = MutableStateFlow<TeamPost?>(null)
    val selectedCommentsPost: StateFlow<TeamPost?> = _selectedCommentsPost.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _isSendingComment = MutableStateFlow(false)
    val isSendingComment: StateFlow<Boolean> = _isSendingComment.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val likedSyncGuard = mutableSetOf<String>()
    private val likeInFlight = mutableSetOf<String>()

    val profileState: StateFlow<CommunityDataState<TrainerProfile>> =
        repository.observeMyProfile()
            .map<TrainerProfile?, CommunityDataState<TrainerProfile>> { prof ->
                if (prof != null) {
                    CommunityDataState.Success(prof)
                } else {
                    CommunityDataState.Success(
                        TrainerProfile(
                            id = currentUserId,
                            userId = currentUserId,
                            displayName = defaultDisplayName.ifBlank { "Dresseur" },
                            avatarType = "trainer",
                            avatarId = TrainerAvatarCatalog.DEFAULT_TRAINER.id,
                            avatarUrl = TrainerAvatarCatalog.DEFAULT_TRAINER.url
                        )
                    )
                }
            }
            .catch { e ->
                val fsEx = generateSequence(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                val ex = fsEx ?: Exception(e)
                handleFirestoreError(ex, OperationType.GET, "profiles/$currentUserId")
                emit(CommunityDataState.Error(friendlyFirestoreMessage(fsEx, "Impossible de charger votre profil.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CommunityDataState.Loading
            )

    val blockedUserIds: StateFlow<Set<String>> =
        repository.observeBlockedUserIds()
            .catch { emit(emptySet()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptySet()
            )

    val feedState: StateFlow<CommunityDataState<List<TeamPost>>> =
        combine(repository.observeFeedPosts(), blockedUserIds) { posts, blocked ->
            posts.filterNot { it.userId in blocked }
        }
            .onEach { posts ->
                syncLikedStatuses(posts.map { it.id })
                // Keep open comments post counts fresh
                val activePost = _selectedCommentsPost.value
                if (activePost != null) {
                    posts.firstOrNull { it.id == activePost.id }?.let { updated ->
                        _selectedCommentsPost.value = updated
                    }
                }
            }
            .map<List<TeamPost>, CommunityDataState<List<TeamPost>>> { posts ->
                CommunityDataState.Success(posts)
            }
            .catch { e ->
                val fsEx = generateSequence(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                val ex = fsEx ?: Exception(e)
                handleFirestoreError(ex, OperationType.LIST, "team_posts")
                emit(CommunityDataState.Error(friendlyFirestoreMessage(fsEx, "Impossible de charger le fil communautaire.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CommunityDataState.Loading
            )

    val activeCommentsState: StateFlow<CommunityDataState<List<TeamComment>>> =
        _selectedCommentsPost
            .flatMapLatest { post ->
                if (post == null) {
                    flowOf(CommunityDataState.Success(emptyList()))
                } else {
                    combine(repository.observeComments(post.id), blockedUserIds) { comments, blocked ->
                        comments.filterNot { it.userId in blocked }
                    }
                        .map<List<TeamComment>, CommunityDataState<List<TeamComment>>> {
                            CommunityDataState.Success(it)
                        }
                        .onStart { emit(CommunityDataState.Loading) }
                        .catch { e ->
                            val fsEx = generateSequence(e) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            handleFirestoreError(fsEx ?: Exception(e), OperationType.LIST, "team_posts/${post.id}/comments")
                            emit(CommunityDataState.Error(friendlyFirestoreMessage(fsEx, "Erreur de chargement des commentaires.")))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CommunityDataState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(defaultDisplayName = defaultDisplayName)
        }
    }

    private fun syncLikedStatuses(postIds: List<String>) {
        val unknownIds = postIds.filter { it.isNotBlank() && it !in likedSyncGuard }
        if (unknownIds.isEmpty()) return
        likedSyncGuard.addAll(unknownIds)
        viewModelScope.launch {
            try {
                val foundLiked = repository.fetchLikedPostIds(unknownIds)
                if (foundLiked.isNotEmpty()) {
                    _likedPostIds.update { it + foundLiked }
                }
            } catch (_: Exception) {
                likedSyncGuard.removeAll(unknownIds.toSet())
            }
        }
    }

    fun currentProfileOrDefault(): TrainerProfile {
        val current = (profileState.value as? CommunityDataState.Success)?.data
        return current ?: TrainerProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = defaultDisplayName.ifBlank { "Dresseur" },
            avatarType = "trainer",
            avatarId = TrainerAvatarCatalog.DEFAULT_TRAINER.id,
            avatarUrl = TrainerAvatarCatalog.DEFAULT_TRAINER.url
        )
    }

    fun saveProfile(
        displayName: String,
        trainerTitle: String,
        bio: String,
        avatarType: String,
        avatarId: String,
        avatarUrl: String,
        favoriteFormat: String,
        bannerType: String = currentProfileOrDefault().bannerType,
        bannerId: String = currentProfileOrDefault().bannerId,
        bannerUrl: String = currentProfileOrDefault().bannerUrl,
        onComplete: () -> Unit = {}
    ) {
        val cleanName = displayName.trim()
        if (cleanName.isBlank()) {
            _feedbackMessage.value = "Veuillez saisir un pseudo de dresseur."
            return
        }
        viewModelScope.launch {
            _isSavingProfile.value = true
            val normAvType = TrainerAvatarCatalog.normalizeAvatarType(avatarType)
            val normBannerType = TrainerAvatarCatalog.normalizeBannerType(bannerType)
            val safeAvUrl = TrainerAvatarCatalog.trustedAvatarUrl(normAvType, avatarUrl.trim().take(500))
            val safeBannerUrl = TrainerAvatarCatalog.trustedBannerUrl(normBannerType, bannerUrl.trim().take(500))
            val effectiveBannerType = if (normBannerType != "preset" && safeBannerUrl.isEmpty()) "preset" else normBannerType
            val updated = currentProfileOrDefault().copy(
                displayName = cleanName.take(40),
                trainerTitle = trainerTitle.trim().take(50),
                bio = bio.trim().take(240),
                avatarType = normAvType,
                avatarId = avatarId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.id },
                avatarUrl = safeAvUrl,
                bannerType = effectiveBannerType,
                bannerId = bannerId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_BANNER.id },
                bannerUrl = safeBannerUrl,
                favoriteFormat = favoriteFormat
            )
            val result = repository.saveProfile(updated)
            _isSavingProfile.value = false
            result.onSuccess {
                _feedbackMessage.value = "Profil Dresseur enregistré !"
                onComplete()
            }.onFailure { err ->
                _feedbackMessage.value = "Erreur profil : ${err.localizedMessage ?: "réessayez."}"
            }
        }
    }

    fun publishCurrentTeam(
        title: String,
        description: String,
        archetypeTag: String,
        members: List<TeamMember>,
        regulation: RegulationRuleset,
        overallScore: Int,
        onPublished: () -> Unit = {}
    ) {
        if (members.isEmpty()) {
            _feedbackMessage.value = "Ajoutez au moins un Pokémon avant de publier votre équipe."
            return
        }
        val cleanTitle = title.trim().ifBlank { "Équipe ${regulation.shortName}" }
        val pokepaste = ShowdownParser.exportPokepaste(
            members = members,
            useStatPoints = regulation.useStatPoints,
            includeTeraType = regulation.allowTera
        )
        if (pokepaste.isBlank()) {
            _feedbackMessage.value = "Impossible d'exporter le Poképaste de cette équipe."
            return
        }
        val profile = currentProfileOrDefault()
        val post = TeamPost(
            userId = currentUserId,
            authorName = profile.displayName,
            authorAvatarType = profile.avatarType,
            authorAvatarId = profile.avatarId,
            authorAvatarUrl = profile.avatarUrl,
            title = cleanTitle.take(80),
            description = description.trim().take(600),
            regulationId = regulation.id,
            regulationShortName = regulation.shortName,
            archetypeTag = archetypeTag.trim().ifBlank { "META" }.take(30),
            pokepaste = pokepaste.take(6000),
            pokemonIds = members.take(6).map { it.activeSpriteId },
            pokemonNames = members.take(6).map { it.species.nameFr },
            pokemonTypes = members.take(6).map { it.activeTypes.firstOrNull()?.id ?: "normal" },
            overallScore = overallScore.coerceIn(0, 100)
        )
        viewModelScope.launch {
            _isPublishing.value = true
            val result = repository.publishTeamPost(post)
            _isPublishing.value = false
            result.onSuccess {
                _feedbackMessage.value = "Équipe publiée dans la communauté !"
                onPublished()
            }.onFailure { err ->
                _feedbackMessage.value = "Échec de publication : ${err.localizedMessage ?: "réessayez."}"
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deleteTeamPost(postId).onSuccess {
                if (_selectedCommentsPost.value?.id == postId) {
                    _selectedCommentsPost.value = null
                }
                _feedbackMessage.value = "Publication supprimée."
            }.onFailure { err ->
                _feedbackMessage.value = "Impossible de supprimer : ${err.localizedMessage ?: "erreur."}"
            }
        }
    }

    fun toggleLike(post: TeamPost) {
        if (!likeInFlight.add(post.id)) return
        val currentlyLiked = post.id in _likedPostIds.value
        // Optimistic toggle
        _likedPostIds.update { if (currentlyLiked) it - post.id else it + post.id }
        viewModelScope.launch {
            try {
                val result = repository.toggleLike(post.id, currentlyLiked)
                result.onFailure { err ->
                    // Revert optimistic state on failure
                    _likedPostIds.update { if (currentlyLiked) it + post.id else it - post.id }
                    _feedbackMessage.value = "Impossible de mettre à jour le J'aime : ${err.localizedMessage ?: ""}"
                }
            } finally {
                likeInFlight.remove(post.id)
            }
        }
    }

    fun openCommentsFor(post: TeamPost) {
        _selectedCommentsPost.value = post
    }

    fun closeComments() {
        _selectedCommentsPost.value = null
    }

    fun postComment(
        postId: String,
        text: String,
        gifUrl: String = "",
        correction: CommentCorrectionDraft? = null,
        onSent: () -> Unit = {}
    ) {
        val clean = text.trim()
        val safeGif = TrainerAvatarCatalog.validateCustomHttpsGifUrl(gifUrl.trim().take(500)) ?: ""
        val validCorrection = correction?.takeIf { it.isNotEmpty }
        if (clean.isBlank() && safeGif.isBlank() && validCorrection == null) return
        val profile = currentProfileOrDefault()
        viewModelScope.launch {
            _isSendingComment.value = true
            val res = repository.addComment(postId, profile, clean, safeGif, validCorrection)
            _isSendingComment.value = false
            res.onSuccess {
                onSent()
            }.onFailure { err ->
                _feedbackMessage.value = "Commentaire non envoyé : ${err.localizedMessage ?: "réessayez."}"
            }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(postId, commentId).onSuccess {
                _feedbackMessage.value = "Commentaire supprimé."
            }.onFailure { err ->
                _feedbackMessage.value = "Erreur suppression : ${err.localizedMessage ?: ""}"
            }
        }
    }

    fun reportPost(post: TeamPost, reason: String) {
        viewModelScope.launch {
            repository.reportContent("post", post.id, post.userId, reason).onSuccess {
                _feedbackMessage.value = "Publication signalée à la modération."
            }.onFailure { err ->
                _feedbackMessage.value = "Signalement impossible : ${err.localizedMessage ?: "réessayez."}"
            }
        }
    }

    fun blockUser(targetUserId: String, authorName: String) {
        viewModelScope.launch {
            repository.blockUser(targetUserId).onSuccess {
                if (_selectedCommentsPost.value?.userId == targetUserId) {
                    _selectedCommentsPost.value = null
                }
                _feedbackMessage.value = "$authorName a été bloqué(e). Ses contenus sont masqués."
            }.onFailure { err ->
                _feedbackMessage.value = "Blocage impossible : ${err.localizedMessage ?: "réessayez."}"
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun friendlyFirestoreMessage(ex: FirebaseFirestoreException?, fallback: String): String {
        return when (ex?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Accès refusé par les règles de sécurité. Reconnectez-vous."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Serveur communautaire temporairement hors ligne."
            else -> fallback
        }
    }
}
