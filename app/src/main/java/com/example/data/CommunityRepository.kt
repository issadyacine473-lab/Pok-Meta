package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.TeamComment
import com.example.model.TeamPost
import com.example.model.TrainerProfile
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CommunityRepository(
    private val firestore: FirebaseFirestore,
    private val currentUserId: String
) {
    private val profilesCol = firestore.collection("profiles")
    private val postsCol = firestore.collection("team_posts")

    fun observeMyProfile(): Flow<TrainerProfile?> =
        profilesCol.document(currentUserId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(TrainerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeFeedPosts(): Flow<List<TeamPost>> =
        postsCol
            .whereEqualTo("visibility", "public")
            .limit(60)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(TeamPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }

    fun observeComments(postId: String): Flow<List<TeamComment>> =
        postsCol.document(postId)
            .collection("comments")
            .whereEqualTo("postId", postId)
            .limit(100)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(TeamComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }

    suspend fun fetchLikedPostIds(postIds: List<String>): Set<String> {
        if (postIds.isEmpty()) return emptySet()
        val liked = mutableSetOf<String>()
        for (pid in postIds.take(40)) {
            try {
                val snap = postsCol.document(pid)
                    .collection("likes")
                    .document(currentUserId)
                    .get()
                    .await()
                if (snap.exists()) liked.add(pid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, "team_posts/$pid/likes/$currentUserId")
            }
        }
        return liked
    }

    suspend fun ensureProfileExists(
        defaultDisplayName: String,
        favoriteFormat: String = RegulationsCatalog.DEFAULT_REGULATION_ID
    ): Result<TrainerProfile> {
        val docRef = profilesCol.document(currentUserId)
        val path = "profiles/$currentUserId"
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    TrainerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return Result.success(existing)
            }
            val cleanName = defaultDisplayName.trim()
                .take(40)
                .ifBlank { "Dresseur ${currentUserId.take(5).uppercase()}" }
            val defaultAvatar = TrainerAvatarCatalog.DEFAULT_TRAINER
            val initial = TrainerProfile(
                id = currentUserId,
                userId = currentUserId,
                displayName = cleanName,
                trainerTitle = "Dresseur",
                bio = "",
                avatarType = "trainer",
                avatarId = defaultAvatar.id,
                avatarUrl = defaultAvatar.url,
                favoriteFormat = favoriteFormat
            )
            docRef.set(initial.toCreateMap()).await()
            Result.success(initial)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(profile: TrainerProfile): Result<Unit> {
        val docRef = profilesCol.document(currentUserId)
        val path = "profiles/$currentUserId"
        return try {
            val snap = docRef.get().await()
            val owned = profile.copy(userId = currentUserId)
            if (snap.exists()) {
                docRef.update(owned.toUpdateMap()).await()
            } else {
                docRef.set(owned.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishTeamPost(post: TeamPost): Result<String> {
        val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val path = "team_posts/$postId"
        return try {
            val payload = post.copy(userId = currentUserId).toCreateMap()
            postsCol.document(postId).set(payload).await()
            Result.success(postId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeamPost(postId: String): Result<Unit> {
        val path = "team_posts/$postId"
        return try {
            postsCol.document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically creates/deletes the user's like marker and increments/decrements likesCount.
     */
    suspend fun toggleLike(postId: String, currentlyLiked: Boolean): Result<Boolean> {
        val postRef = postsCol.document(postId)
        val likeRef = postRef.collection("likes").document(currentUserId)
        val path = "team_posts/$postId/likes/$currentUserId"
        return try {
            val batch = firestore.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "postId" to postId,
                        "userId" to currentUserId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(!currentlyLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, profile: TrainerProfile, text: String): Result<Unit> {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Commentaire vide."))
        val commentId = "cmt_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val postRef = postsCol.document(postId)
        val commentRef = postRef.collection("comments").document(commentId)
        val path = "team_posts/$postId/comments/$commentId"
        return try {
            val comment = TeamComment(
                postId = postId,
                userId = currentUserId,
                authorName = profile.displayName,
                authorAvatarType = profile.avatarType,
                authorAvatarId = profile.avatarId,
                authorAvatarUrl = profile.avatarUrl,
                text = cleanText.take(500)
            )
            val batch = firestore.batch()
            batch.set(commentRef, comment.toCreateMap())
            batch.update(
                postRef,
                mapOf(
                    "lastCommentId" to commentId,
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        val postRef = postsCol.document(postId)
        val commentRef = postRef.collection("comments").document(commentId)
        val path = "team_posts/$postId/comments/$commentId"
        return try {
            val batch = firestore.batch()
            batch.delete(commentRef)
            batch.update(
                postRef,
                mapOf(
                    "lastCommentId" to commentId,
                    "commentsCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
