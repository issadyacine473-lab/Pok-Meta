package com.example.model

import androidx.annotation.Keep
import com.example.data.RegulationsCatalog
import com.example.data.TrainerAvatarCatalog
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class TrainerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Dresseur",
    val trainerTitle: String = "Dresseur Stratège",
    val bio: String = "",
    val avatarType: String = "trainer", // "trainer" | "pokemon" | "pokemon_gif" | "custom_gif"
    val avatarId: String = TrainerAvatarCatalog.DEFAULT_TRAINER.id,
    val avatarUrl: String = TrainerAvatarCatalog.DEFAULT_TRAINER.url,
    val bannerType: String = "preset", // "preset" | "pokemon_gif" | "custom_gif"
    val bannerId: String = TrainerAvatarCatalog.DEFAULT_BANNER.id,
    val bannerUrl: String = "",
    val favoriteFormat: String = RegulationsCatalog.DEFAULT_REGULATION_ID,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val normAvType = TrainerAvatarCatalog.normalizeAvatarType(avatarType)
        val normBannerType = TrainerAvatarCatalog.normalizeBannerType(bannerType)
        val safeAvUrl = TrainerAvatarCatalog.trustedAvatarUrl(normAvType, avatarUrl.trim().take(500))
        val safeBannerUrl = TrainerAvatarCatalog.trustedBannerUrl(normBannerType, bannerUrl.trim().take(500))
        val effectiveBannerType = if (normBannerType != "preset" && safeBannerUrl.isEmpty()) "preset" else normBannerType
        return mapOf(
            "userId" to userId,
            "displayName" to displayName.trim().take(40).ifBlank { "Dresseur" },
            "trainerTitle" to trainerTitle.trim().take(50),
            "bio" to bio.trim().take(240),
            "avatarType" to normAvType,
            "avatarId" to avatarId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.id },
            "avatarUrl" to safeAvUrl,
            "bannerType" to effectiveBannerType,
            "bannerId" to bannerId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_BANNER.id },
            "bannerUrl" to safeBannerUrl,
            "favoriteFormat" to favoriteFormat.trim().take(60).ifBlank { RegulationsCatalog.DEFAULT_REGULATION_ID },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toUpdateMap(): Map<String, Any> {
        val normAvType = TrainerAvatarCatalog.normalizeAvatarType(avatarType)
        val normBannerType = TrainerAvatarCatalog.normalizeBannerType(bannerType)
        val safeAvUrl = TrainerAvatarCatalog.trustedAvatarUrl(normAvType, avatarUrl.trim().take(500))
        val safeBannerUrl = TrainerAvatarCatalog.trustedBannerUrl(normBannerType, bannerUrl.trim().take(500))
        val effectiveBannerType = if (normBannerType != "preset" && safeBannerUrl.isEmpty()) "preset" else normBannerType
        return mapOf(
            "displayName" to displayName.trim().take(40).ifBlank { "Dresseur" },
            "trainerTitle" to trainerTitle.trim().take(50),
            "bio" to bio.trim().take(240),
            "avatarType" to normAvType,
            "avatarId" to avatarId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.id },
            "avatarUrl" to safeAvUrl,
            "bannerType" to effectiveBannerType,
            "bannerId" to bannerId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_BANNER.id },
            "bannerUrl" to safeBannerUrl,
            "favoriteFormat" to favoriteFormat.trim().take(60).ifBlank { RegulationsCatalog.DEFAULT_REGULATION_ID },
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class TeamPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "Dresseur",
    val authorAvatarType: String = "trainer",
    val authorAvatarId: String = TrainerAvatarCatalog.DEFAULT_TRAINER.id,
    val authorAvatarUrl: String = TrainerAvatarCatalog.DEFAULT_TRAINER.url,
    val title: String = "",
    val description: String = "",
    val regulationId: String = RegulationsCatalog.DEFAULT_REGULATION_ID,
    val regulationShortName: String = "Champions M-D",
    val archetypeTag: String = "META",
    val pokepaste: String = "",
    val pokemonIds: List<Int> = emptyList(),
    val pokemonNames: List<String> = emptyList(),
    val pokemonTypes: List<String> = emptyList(),
    val overallScore: Int = 0,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val normAvType = TrainerAvatarCatalog.normalizeAvatarType(authorAvatarType)
        val safeAvUrl = TrainerAvatarCatalog.trustedAvatarUrl(normAvType, authorAvatarUrl.trim().take(500))
        return mapOf(
            "userId" to userId,
            "authorName" to authorName.trim().take(40).ifBlank { "Dresseur" },
            "authorAvatarType" to normAvType,
            "authorAvatarId" to authorAvatarId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.id },
            "authorAvatarUrl" to safeAvUrl,
            "title" to title.trim().take(80).ifBlank { "Équipe PokéMeta" },
            "description" to description.trim().take(600),
            "regulationId" to regulationId.trim().take(50).ifBlank { RegulationsCatalog.DEFAULT_REGULATION_ID },
            "regulationShortName" to regulationShortName.trim().take(40).ifBlank { "Champions M-D" },
            "archetypeTag" to archetypeTag.trim().take(30).ifBlank { "META" },
            "pokepaste" to pokepaste.trim().take(6000),
            "pokemonIds" to pokemonIds.take(6),
            "pokemonNames" to pokemonNames.take(6),
            "pokemonTypes" to pokemonTypes.take(6),
            "overallScore" to overallScore.coerceIn(0, 100),
            "likesCount" to 0,
            "commentsCount" to 0,
            "visibility" to "public",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

data class CommentCorrectionDraft(
    val summary: String = "",
    val outName: String = "",
    val outId: Int = 0,
    val inName: String = "",
    val inId: Int = 0,
    val pokepaste: String = ""
) {
    val isNotEmpty: Boolean
        get() = summary.isNotBlank() || inName.isNotBlank() || pokepaste.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class TeamComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val authorName: String = "Dresseur",
    val authorAvatarType: String = "trainer",
    val authorAvatarId: String = TrainerAvatarCatalog.DEFAULT_TRAINER.id,
    val authorAvatarUrl: String = TrainerAvatarCatalog.DEFAULT_TRAINER.url,
    val text: String = "",
    val gifUrl: String = "",
    val correctionSummary: String = "",
    val correctionOutName: String = "",
    val correctionOutId: Int = 0,
    val correctionInName: String = "",
    val correctionInId: Int = 0,
    val correctionPokepaste: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val hasGif: Boolean
        get() = TrainerAvatarCatalog.validateCustomHttpsGifUrl(gifUrl) != null

    val hasCorrection: Boolean
        get() = correctionSummary.isNotBlank() ||
            correctionInName.isNotBlank() ||
            correctionPokepaste.isNotBlank()

    fun toCreateMap(): Map<String, Any> {
        val normAvType = TrainerAvatarCatalog.normalizeAvatarType(authorAvatarType)
        val safeAvUrl = TrainerAvatarCatalog.trustedAvatarUrl(normAvType, authorAvatarUrl.trim().take(500))
        val safeGifUrl = TrainerAvatarCatalog.validateCustomHttpsGifUrl(gifUrl.trim().take(500)) ?: ""
        return mapOf(
            "postId" to postId,
            "userId" to userId,
            "authorName" to authorName.trim().take(40).ifBlank { "Dresseur" },
            "authorAvatarType" to normAvType,
            "authorAvatarId" to authorAvatarId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.id },
            "authorAvatarUrl" to safeAvUrl,
            "text" to text.trim().take(500),
            "gifUrl" to safeGifUrl,
            "correctionSummary" to correctionSummary.trim().take(160),
            "correctionOutName" to correctionOutName.trim().take(60),
            "correctionOutId" to correctionOutId.coerceIn(0, 99999),
            "correctionInName" to correctionInName.trim().take(60),
            "correctionInId" to correctionInId.coerceIn(0, 99999),
            "correctionPokepaste" to correctionPokepaste.trim().take(6000),
            "createdAt" to FieldValue.serverTimestamp()
        )
    }
}
