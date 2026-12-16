package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AppThemeId
import com.example.model.Appearance
import com.example.model.SavedTeam
import com.example.model.SpriteMode
import com.example.model.isExample
import com.example.pro.BillingPlan
import com.example.pro.ServerEntitlementSnapshot
import com.example.pro.SubscriptionStatus
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

enum class ConflictResolutionChoice {
    KEEP_LOCAL,
    USE_CLOUD,
    MERGE_BOTH
}

data class SyncConflict(
    val teamId: String,
    val localTeam: SavedTeam,
    val cloudTeam: SavedTeam,
    val localUpdatedAtMs: Long,
    val cloudUpdatedAtMs: Long
)

data class RemoteUserPreferences(
    val appearance: Appearance? = null,
    val proTheme: AppThemeId? = null,
    val spriteMode: SpriteMode? = null,
    val defaultFormatId: String? = null,
    val onboardingCompleted: Boolean = false,
    val onboardingStep: Int = 0,
    val isLegacyExistingUser: Boolean = false
)

data class CloudSyncSummary(
    val isSyncing: Boolean = false,
    val lastSyncedAtEpochMs: Long = 0L,
    val syncedTeamsCount: Int = 0,
    val syncedTournamentsCount: Int = 0,
    val conflicts: List<SyncConflict> = emptyList(),
    val statusMessageFr: String = "Prêt à synchroniser (sauvegarde locale active)."
)

/**
 * Private Firebase Firestore Cloud Sync & read-only Pro Entitlement repository.
 *
 * Security invariants:
 * - Always initialized with named DB (`R.string.firestore_database_id`).
 * - Strictly scoped under `/users/{currentUserId}/...` and gated behind Google Sign-In.
 * - NEVER writes to `/users/{uid}/entitlements/pro` (read-only server-verified entitlement).
 * - Never deletes local user data when Pro is inactive or offline.
 */
class CloudSyncRepository(
    private val firestore: FirebaseFirestore,
    private val currentUserId: String
) {

    private fun requireUid(): String {
        check(currentUserId.isNotBlank()) { "Authenticated userId is required for Cloud Sync." }
        return currentUserId
    }

    private fun userRoot() = firestore.collection("users").document(requireUid())
    private fun teamsCol() = userRoot().collection("teams")
    private fun tournamentsCol() = userRoot().collection("tournaments")
    private fun preferencesDoc() = userRoot().collection("preferences").document("main")
    private fun entitlementDoc() = userRoot().collection("entitlements").document("pro")
    private fun blockedCol() = userRoot().collection("blocked")

    /**
     * Read-only real-time listener on server-verified Pro entitlements.
     * Clients cannot write to `/users/{uid}/entitlements/pro` (enforced in firestore.rules).
     */
    fun observeServerEntitlement(): Flow<ServerEntitlementSnapshot> =
        entitlementDoc()
            .snapshots()
            .map { snap -> parseEntitlementSnapshot(snap) }

    private fun parseEntitlementSnapshot(snap: DocumentSnapshot): ServerEntitlementSnapshot {
        if (!snap.exists()) return ServerEntitlementSnapshot()
        val data = snap.data.orEmpty()
        val statusStr = (data["status"] as? String).orEmpty().uppercase()
        val status = SubscriptionStatus.entries.firstOrNull { it.name == statusStr }
            ?: SubscriptionStatus.FREE
        val planStr = (data["planId"] as? String).orEmpty().lowercase()
        val plan = BillingPlan.entries.firstOrNull { it.planId == planStr }
        val expiresAt = (data["expiresAtEpochMs"] as? Number)?.toLong()
        val lastVerified = (data["lastVerifiedAtEpochMs"] as? Number)?.toLong()
            ?: snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: 0L
        val isProActive = status in setOf(
            SubscriptionStatus.ACTIVE,
            SubscriptionStatus.GRACE_PERIOD,
            SubscriptionStatus.CANCELLED_ACTIVE
        )
        return ServerEntitlementSnapshot(
            isPro = isProActive,
            planId = plan?.planId ?: planStr.ifBlank { null },
            status = status,
            expiresAtEpochMs = expiresAt,
            source = "firestore",
            syncedAtEpochMs = lastVerified
        )
    }

    /**
     * Loads the signed-in user's synced display & onboarding preferences from Firestore.
     * Existing accounts that already have a profile or private teams before onboarding existed
     * are detected safely so their settings are preserved and onboarding is never forced on them.
     */
    suspend fun loadRemotePreferences(): Result<RemoteUserPreferences?> {
        val uid = requireUid()
        val path = "users/$uid/preferences/main"
        return try {
            val snap = preferencesDoc().get().await()
            if (snap.exists()) {
                val data = snap.data.orEmpty()
                val appearance = (data["appearance"] as? String)?.let { raw ->
                    Appearance.entries.firstOrNull { it.name == raw }
                }
                val proTheme = (data["proTheme"] as? String)?.let { raw ->
                    AppThemeId.entries.firstOrNull { it.name == raw }
                }
                val spriteMode = (data["spriteMode"] as? String)?.let { raw ->
                    SpriteMode.entries.firstOrNull { it.name == raw }
                }
                val defaultFormat = (data["defaultFormatId"] as? String)?.takeIf { it.isNotBlank() }
                val hasExplicitFlag = data.containsKey("onboardingCompleted")
                val completed = if (hasExplicitFlag) {
                    (data["onboardingCompleted"] as? Boolean) ?: false
                } else {
                    true // Legacy 6-field document from an existing account
                }
                val step = ((data["onboardingStep"] as? Number)?.toInt() ?: 0).coerceIn(0, 2)
                return Result.success(
                    RemoteUserPreferences(
                        appearance = appearance,
                        proTheme = proTheme,
                        spriteMode = spriteMode,
                        defaultFormatId = defaultFormat,
                        onboardingCompleted = completed,
                        onboardingStep = step,
                        isLegacyExistingUser = !hasExplicitFlag
                    )
                )
            }

            // No preferences document exists yet -> user has not completed first-login personalization.
            // Existing accounts that already saved preferences before onboarding existed are handled
            // above via the existing preferences document without the onboardingCompleted field.
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Persists the signed-in user's theme, Pokémon sprite style, default format, and
     * first-login personalization state to Firestore so choices stay synced across devices.
     */
    suspend fun saveUserPreferences(
        appearance: Appearance,
        proTheme: AppThemeId,
        spriteMode: SpriteMode,
        defaultFormatId: String?,
        onboardingCompleted: Boolean,
        onboardingStep: Int
    ): Result<Unit> {
        val uid = requireUid()
        val path = "users/$uid/preferences/main"
        return try {
            preferencesDoc().set(
                mapOf(
                    "userId" to uid,
                    "proTheme" to proTheme.name.take(40),
                    "appearance" to appearance.name.take(30),
                    "defaultFormatId" to defaultFormatId.orEmpty().take(50),
                    "spriteMode" to spriteMode.name,
                    "onboardingCompleted" to onboardingCompleted,
                    "onboardingStep" to onboardingStep.coerceIn(0, 2),
                    "updatedAtEpochMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Performs a bidirectional private Cloud Sync for personal SavedTeams, TournamentDossiers,
     * and DisplayPreferences. Detects conflicting edits on the same team ID without silent data loss.
     */
    suspend fun syncWorkspace(
        localTeams: List<SavedTeam>,
        localDossiers: List<TournamentDossier>,
        proThemeName: String,
        appearanceName: String,
        defaultFormatId: String?,
        spriteModeName: String = SpriteMode.OFFICIAL_ARTWORK.name,
        onboardingCompleted: Boolean = true,
        onboardingStep: Int = 2
    ): Result<Triple<List<SavedTeam>, List<TournamentDossier>, CloudSyncSummary>> {
        val uid = requireUid()
        val personalLocal = localTeams.filterNot { it.isExample || it.id.startsWith("preset_") }
        val examples = localTeams.filter { it.isExample || it.id.startsWith("preset_") }
        val teamsPath = "users/$uid/teams"

        return try {
            // 1. Fetch remote private teams
            val remoteTeamSnap = teamsCol().limit(100).get().await()
            val remoteTeamsById = mutableMapOf<String, Pair<SavedTeam, Long>>()
            for (doc in remoteTeamSnap.documents) {
                val payload = doc.getString("payloadJson") ?: continue
                val decoded = runCatching {
                    TeamStorageRepository.deserializeSavedTeamsFromJson(payload).firstOrNull()
                }.getOrNull() ?: continue
                val remoteUpdated = (doc.get("updatedAtEpochMs") as? Number)?.toLong() ?: decoded.lastModifiedEpochMs
                remoteTeamsById[doc.id] = decoded.copy(id = doc.id) to remoteUpdated
            }

            val mergedPersonal = linkedMapOf<String, SavedTeam>()
            val conflicts = mutableListOf<SyncConflict>()
            val toUpload = mutableListOf<SavedTeam>()

            for (local in personalLocal) {
                val remotePair = remoteTeamsById.remove(local.id)
                if (remotePair == null) {
                    mergedPersonal[local.id] = local
                    toUpload += local
                } else {
                    val (remoteTeam, remoteUpdated) = remotePair
                    val localHash = sha256(
                        TeamStorageRepository.serializeSavedTeamsToJson(listOf(local.copy(lastModifiedEpochMs = 0L)))
                    )
                    val remoteHash = sha256(
                        TeamStorageRepository.serializeSavedTeamsToJson(listOf(remoteTeam.copy(lastModifiedEpochMs = 0L)))
                    )
                    when {
                        localHash == remoteHash -> {
                            mergedPersonal[local.id] = if (local.lastModifiedEpochMs >= remoteUpdated) local else remoteTeam
                        }
                        kotlin.math.abs(local.lastModifiedEpochMs - remoteUpdated) > 60_000L &&
                            local.members != remoteTeam.members -> {
                            // Genuine conflict: keep local intact until user picks a resolution
                            mergedPersonal[local.id] = local
                            conflicts += SyncConflict(
                                teamId = local.id,
                                localTeam = local,
                                cloudTeam = remoteTeam,
                                localUpdatedAtMs = local.lastModifiedEpochMs,
                                cloudUpdatedAtMs = remoteUpdated
                            )
                        }
                        local.lastModifiedEpochMs >= remoteUpdated -> {
                            mergedPersonal[local.id] = local
                            toUpload += local
                        }
                        else -> {
                            mergedPersonal[local.id] = remoteTeam
                        }
                    }
                }
            }

            // Remaining remote-only teams are pulled safely into local library
            for ((id, pair) in remoteTeamsById) {
                mergedPersonal[id] = pair.first
            }

            // Push new/updated local teams
            for (team in toUpload.take(60)) {
                val safeId = sanitizeDocId(team.id)
                val payload = TeamStorageRepository.serializeSavedTeamsToJson(listOf(team))
                if (payload.length <= 48_000) {
                    teamsCol().document(safeId).set(
                        mapOf(
                            "userId" to uid,
                            "name" to team.name.trim().take(80).ifBlank { "Équipe" },
                            "regulationId" to team.regulationId.take(50),
                            "payloadJson" to payload,
                            "payloadHash" to sha256(payload),
                            "updatedAtEpochMs" to team.lastModifiedEpochMs.coerceAtLeast(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // 2. Sync Tournament Dossiers (last-write-wins merge by updatedAtEpochMs)
            val remoteTourneySnap = tournamentsCol().limit(50).get().await()
            val mergedDossiers = linkedMapOf<String, TournamentDossier>()
            for (d in localDossiers) mergedDossiers[d.id] = d
            for (doc in remoteTourneySnap.documents) {
                val payload = doc.getString("payloadJson") ?: continue
                val remoteDossier = runCatching {
                    TournamentRepository.decodeDossier(JSONObject(payload))
                }.getOrNull() ?: continue
                val localExisting = mergedDossiers[remoteDossier.id]
                if (localExisting == null || remoteDossier.updatedAtEpochMs > localExisting.updatedAtEpochMs) {
                    mergedDossiers[remoteDossier.id] = remoteDossier
                }
            }
            for (dossier in mergedDossiers.values.take(30)) {
                val safeId = sanitizeDocId(dossier.id)
                val payload = TournamentRepository.encodeDossier(dossier).toString()
                if (payload.length <= 48_000) {
                    tournamentsCol().document(safeId).set(
                        mapOf(
                            "userId" to uid,
                            "title" to dossier.title.trim().take(80).ifBlank { "Tournoi" },
                            "payloadJson" to payload,
                            "updatedAtEpochMs" to dossier.updatedAtEpochMs.coerceAtLeast(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // 3. Sync lightweight preferences
            preferencesDoc().set(
                mapOf(
                    "userId" to uid,
                    "proTheme" to proThemeName.take(40),
                    "appearance" to appearanceName.take(30),
                    "defaultFormatId" to defaultFormatId.orEmpty().take(50),
                    "spriteMode" to spriteModeName,
                    "onboardingCompleted" to onboardingCompleted,
                    "onboardingStep" to onboardingStep.coerceIn(0, 2),
                    "updatedAtEpochMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val finalTeams = mergedPersonal.values.sortedByDescending { it.lastModifiedEpochMs } + examples
            val finalDossiers = mergedDossiers.values.sortedByDescending { it.updatedAtEpochMs }
            val summary = CloudSyncSummary(
                isSyncing = false,
                lastSyncedAtEpochMs = System.currentTimeMillis(),
                syncedTeamsCount = mergedPersonal.size,
                syncedTournamentsCount = finalDossiers.size,
                conflicts = conflicts,
                statusMessageFr = if (conflicts.isEmpty()) {
                    "Synchronisation réussie (${mergedPersonal.size} équipe(s), ${finalDossiers.size} tournoi(s))."
                } else {
                    "${conflicts.size} conflit(s) détecté(s) — choisissez la version à conserver."
                }
            )
            Result.success(Triple(finalTeams, finalDossiers, summary))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, teamsPath)
            Result.failure(e)
        }
    }

    suspend fun pushSingleTeam(team: SavedTeam): Result<Unit> {
        val uid = requireUid()
        val safeId = sanitizeDocId(team.id)
        val path = "users/$uid/teams/$safeId"
        return try {
            val payload = TeamStorageRepository.serializeSavedTeamsToJson(listOf(team))
            if (payload.length > 48_000) {
                return Result.failure(IllegalArgumentException("Équipe trop volumineuse pour la synchronisation."))
            }
            teamsCol().document(safeId).set(
                mapOf(
                    "userId" to uid,
                    "name" to team.name.trim().take(80).ifBlank { "Équipe" },
                    "regulationId" to team.regulationId.take(50),
                    "payloadJson" to payload,
                    "payloadHash" to sha256(payload),
                    "updatedAtEpochMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Resolves a sync conflict without losing data.
     * - KEEP_LOCAL: pushes local team to cloud.
     * - USE_CLOUD: returns cloud team to overwrite local slot.
     * - MERGE_BOTH: keeps local team AND saves cloud team as an independent copy.
     */
    suspend fun resolveConflict(
        conflict: SyncConflict,
        choice: ConflictResolutionChoice
    ): Result<List<SavedTeam>> {
        return when (choice) {
            ConflictResolutionChoice.KEEP_LOCAL -> {
                val updated = conflict.localTeam.copy(lastModifiedEpochMs = System.currentTimeMillis())
                pushSingleTeam(updated).map { listOf(updated) }
            }
            ConflictResolutionChoice.USE_CLOUD -> {
                Result.success(listOf(conflict.cloudTeam))
            }
            ConflictResolutionChoice.MERGE_BOTH -> {
                val keptLocal = conflict.localTeam.copy(lastModifiedEpochMs = System.currentTimeMillis())
                val cloudCopy = conflict.cloudTeam.copy(
                    id = "team_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                    name = "${conflict.cloudTeam.name} (Cloud)".take(72),
                    lastModifiedEpochMs = System.currentTimeMillis()
                )
                pushSingleTeam(keptLocal)
                pushSingleTeam(cloudCopy).map { listOf(keptLocal, cloudCopy) }
            }
        }
    }

    /**
     * Deletes all private cloud documents belonging to the signed-in user (Play Policy Account Deletion).
     * Does not touch read-only server entitlement documents.
     */
    suspend fun deleteAllPrivateUserData(): Result<Unit> {
        val uid = requireUid()
        return try {
            for (col in listOf(teamsCol(), tournamentsCol(), blockedCol())) {
                val docs = col.limit(100).get().await().documents
                for (doc in docs) {
                    doc.reference.delete().await()
                }
            }
            runCatching { preferencesDoc().delete().await() }
            runCatching { firestore.collection("profiles").document(uid).delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        return cleaned.ifBlank { "item_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
