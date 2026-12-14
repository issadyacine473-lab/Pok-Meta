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
    val avatarType: String = "trainer", // "trainer" | "pokemon"
    val avatarId: String = TrainerAvatarCatalog.DEFAULT_TRAINER.id,
    val avatarUrl: String = TrainerAvatarCatalog.DEFAULT_TRAINER.url,
    val favoriteFormat: String = RegulationsCatalog.DEFAULT_REGULATION_ID,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.trim().take(40).ifBlank { "Dresseur" },
        "trainerTitle" to trainerTitle.trim().take(50),
        "bio" to bio.trim().take(240),
        "avatarType" to if (avatarType == "pokemon") "pokemon" else "trainer",
        "avatarId" to avatarId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.id },
        "avatarUrl" to avatarUrl.trim().take(300).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.url },
        "favoriteFormat" to favoriteFormat.trim().take(60).ifBlank { RegulationsCatalog.DEFAULT_REGULATION_ID },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "displayName" to displayName.trim().take(40).ifBlank { "Dresseur" },
        "trainerTitle" to trainerTitle.trim().take(50),
        "bio" to bio.trim().take(240),
        "avatarType" to if (avatarType == "pokemon") "pokemon" else "trainer",
        "avatarId" to avatarId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.id },
        "avatarUrl" to avatarUrl.trim().take(300).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.url },
        "favoriteFormat" to favoriteFormat.trim().take(60).ifBlank { RegulationsCatalog.DEFAULT_REGULATION_ID },
        "updatedAt" to FieldValue.serverTimestamp()
    )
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
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "authorName" to authorName.trim().take(40).ifBlank { "Dresseur" },
        "authorAvatarType" to if (authorAvatarType == "pokemon") "pokemon" else "trainer",
        "authorAvatarId" to authorAvatarId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.id },
        "authorAvatarUrl" to authorAvatarUrl.trim().take(300).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.url },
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
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "postId" to postId,
        "userId" to userId,
        "authorName" to authorName.trim().take(40).ifBlank { "Dresseur" },
        "authorAvatarType" to if (authorAvatarType == "pokemon") "pokemon" else "trainer",
        "authorAvatarId" to authorAvatarId.trim().take(60).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.id },
        "authorAvatarUrl" to authorAvatarUrl.trim().take(300).ifBlank { TrainerAvatarCatalog.DEFAULT_TRAINER.url },
        "text" to text.trim().take(500),
        "createdAt" to FieldValue.serverTimestamp()
    )
}
