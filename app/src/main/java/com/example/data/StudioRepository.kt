package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing cloud storage.")
        }
        return uid
    }

    // --- Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, displayName: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifEmpty { "RonMaster Creator" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "planTier" to PlanTier.FREE.name,
                    "storageQuotaMb" to PlanTier.FREE.quotaMb,
                    "storageUsedMb" to 0L,
                    "defaultResolution" to ResolutionOption.UHD_4K.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlanTier(userId: String, tier: PlanTier): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            db.collection("users").document(uid).update(
                mapOf(
                    "planTier" to tier.name,
                    "storageQuotaMb" to tier.quotaMb,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStorageUsed(userId: String, usedMb: Long): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val clamped = usedMb.coerceIn(0L, 204800L)
            db.collection("users").document(uid).update(
                mapOf(
                    "storageUsedMb" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Projects ---

    fun observeProjects(userId: String): Flow<List<StudioProject>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = db.collection("users").document(userId).collection("projects")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun createProject(project: StudioProject): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("projects")
            val docRef = colRef.document()
            docPath = docRef.path
            val safeTitle = project.title.trim().ifEmpty { "Untitled Cut" }.take(80)
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "aspectRatio" to project.aspectRatio,
                "resolution" to project.resolution,
                "fps" to project.fps.let { if (it in listOf(24L, 30L, 60L)) it else 60L },
                "durationSec" to project.durationSec.coerceIn(1L, 3600L),
                "activeFilter" to project.activeFilter,
                "filterIntensity" to project.filterIntensity.coerceIn(0L, 100L),
                "exposure" to project.exposure.coerceIn(-50L, 50L),
                "contrast" to project.contrast.coerceIn(-50L, 50L),
                "saturation" to project.saturation.coerceIn(-50L, 50L),
                "activeTransition" to project.activeTransition,
                "transitionDurationMs" to project.transitionDurationMs.coerceIn(150L, 2000L),
                "masterVolume" to project.masterVolume.coerceIn(0L, 150L),
                "voiceGainDb" to project.voiceGainDb.coerceIn(-24L, 12L),
                "musicVolume" to project.musicVolume.coerceIn(0L, 100L),
                "noiseReduction" to project.noiseReduction.coerceIn(0L, 100L),
                "eqPreset" to project.eqPreset,
                "clipCount" to project.clipCount.coerceIn(0L, 50L),
                "coverKey" to project.coverKey,
                "status" to project.status,
                "cloudSizeMb" to project.cloudSizeMb.coerceIn(0L, 20000L),
                "socialTarget" to project.socialTarget,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProjectFields(projectId: String, updates: Map<String, Any>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
            docPath = docRef.path
            val safeUpdates = updates.toMutableMap().apply {
                remove("id")
                remove("userId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val projRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
            docPath = projRef.path
            val clips = projRef.collection("clips").get().await()
            for (clip in clips.documents) {
                clip.reference.delete().await()
            }
            projRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Clips ---

    fun observeClips(userId: String, projectId: String): Flow<List<TimelineClip>> = flow {
        require(userId.isNotBlank() && projectId.isNotBlank()) { "User and Project IDs must not be blank" }
        val colRef = db.collection("users").document(userId)
            .collection("projects").document(projectId)
            .collection("clips")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TimelineClip::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.orderIndex }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun addClip(projectId: String, clip: TimelineClip): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/$projectId/clips"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("clips").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "projectId" to projectId,
                "trackType" to clip.trackType,
                "label" to clip.label.trim().ifEmpty { "Clip" }.take(60),
                "sourceKey" to clip.sourceKey,
                "localUri" to clip.localUri.take(500),
                "startMs" to clip.startMs.coerceIn(0L, 3600000L),
                "durationMs" to clip.durationMs.coerceIn(500L, 3600000L),
                "trimStartMs" to clip.trimStartMs.coerceIn(0L, 3600000L),
                "volume" to clip.volume.coerceIn(0L, 150L),
                "speedPercent" to clip.speedPercent.coerceIn(25L, 400L),
                "transitionAfter" to clip.transitionAfter,
                "muted" to clip.muted,
                "orderIndex" to clip.orderIndex.coerceIn(0L, 100L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateClipFields(
        projectId: String,
        clipId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/$projectId/clips/$clipId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank() && clipId.isNotBlank()) { "IDs must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("clips").document(clipId)
            docPath = docRef.path
            val safeUpdates = updates.toMutableMap().apply {
                remove("id")
                remove("userId")
                remove("projectId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClip(projectId: String, clipId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/$projectId/clips/$clipId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank() && clipId.isNotBlank()) { "IDs must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("clips").document(clipId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Exports ---

    fun observeExports(userId: String): Flow<List<ExportRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = db.collection("users").document(userId).collection("exports")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExportRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordExport(record: ExportRecord): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/exports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("exports").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "projectId" to record.projectId,
                "projectTitle" to record.projectTitle.trim().ifEmpty { "RonMaster Export" }.take(80),
                "resolution" to record.resolution,
                "codec" to record.codec,
                "fps" to record.fps.let { if (it in listOf(24L, 30L, 60L)) it else 60L },
                "bitrateMbps" to record.bitrateMbps.coerceIn(8L, 150L),
                "estimatedSizeMb" to record.estimatedSizeMb.coerceIn(1L, 50000L),
                "destination" to record.destination,
                "status" to record.status,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateExportStatus(exportId: String, status: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/exports/$exportId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("exports").document(exportId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExport(exportId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/exports/$exportId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("exports").document(exportId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
