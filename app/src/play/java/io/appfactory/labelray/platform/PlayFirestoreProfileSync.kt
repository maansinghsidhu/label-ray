package io.appfactory.labelray.platform

import com.google.firebase.FirebaseException
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import kotlinx.coroutines.CancellationException

internal object PlayFirestoreProfileSync {
    private const val MAX_FIRESTORE_BATCH_OPS = 450

    suspend fun syncProfiles(
        uid: String,
        profiles: List<FamilyMemberProfile>,
        now: Long,
    ): Result<Int> = try {
        val firestore = PlayFirebaseEnv.namedFirestore()
        val col = firestore.collection("users").document(uid).collection("profiles")
        val existingDocs = col.get().awaitTask().documents
        val localIds = profiles.mapTo(HashSet()) { it.id.toString() }
        val deleteIds = existingDocs.map { it.id }.filter { it !in localIds }
        commitBatches(firestore, col, profiles, deleteIds, now)
        Result.success(profiles.size)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseException) {
        Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
    } catch (e: IllegalStateException) {
        Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
    }

    suspend fun deleteAllUserProfiles(uid: String): Result<Unit> = try {
        val firestore = PlayFirebaseEnv.namedFirestore()
        val col = firestore.collection("users").document(uid).collection("profiles")
        val snapshot = col.get().awaitTask()
        for (chunk in snapshot.documents.chunked(MAX_FIRESTORE_BATCH_OPS)) {
            val batch = firestore.batch()
            chunk.forEach { doc -> batch.delete(doc.reference) }
            batch.commit().awaitTask()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseException) {
        Result.failure(e)
    } catch (e: IllegalStateException) {
        Result.failure(e)
    }

    private suspend fun commitBatches(
        firestore: FirebaseFirestore,
        col: CollectionReference,
        profiles: List<FamilyMemberProfile>,
        deleteIds: List<String>,
        now: Long,
    ) {
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        for (profile in profiles) {
            val docId = profile.id.toString().take(64)
            val safeName =
                profile.name
                    .trim()
                    .ifEmpty { "Profile" }
                    .take(FamilyProfileRepository.MAX_PROFILE_NAME_LENGTH)
            val payload =
                mapOf(
                    "name" to safeName,
                    "presets" to profile.presets.take(FamilyProfileRepository.MAX_PRESETS_PER_PROFILE).map { it.id },
                    "customAvoid" to
                        profile.customAvoidTerms
                            .map { it.trim().take(FamilyProfileRepository.MAX_TERM_LENGTH) }
                            .filter { it.isNotEmpty() }
                            .take(FamilyProfileRepository.MAX_CUSTOM_AVOID_TERMS),
                    "isActive" to profile.isActive,
                    "updatedAt" to now,
                )
            ops += { batch -> batch.set(col.document(docId), payload) }
        }
        for (staleId in deleteIds) {
            ops += { batch -> batch.delete(col.document(staleId)) }
        }
        for (chunk in ops.chunked(MAX_FIRESTORE_BATCH_OPS)) {
            val batch = firestore.batch()
            chunk.forEach { applyOp -> applyOp(batch) }
            batch.commit().awaitTask()
        }
    }
}
