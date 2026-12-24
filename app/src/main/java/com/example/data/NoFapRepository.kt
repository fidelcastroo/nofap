package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.UserProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NoFapRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(createConfiguredFirestore(context))

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapmalısın.")
    }

    fun observeProgress(expectedUserId: String): Flow<UserProgress> = flow {
        val uid = expectedUserId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid"
        val docRef = db.collection("users").document(uid)

        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        UserProgress()
                    } else {
                        snapshot.toObject(
                            UserProgress::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserProgress()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) {
                        throw error
                    }
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserDocument(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(UserProgress().toFirestorePayload()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProgress(progress: UserProgress): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid)
                .set(progress.toFirestorePayload())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserDocument(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        @Volatile
        private var cachedDb: FirebaseFirestore? = null

        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            cachedDb?.let { return it }
            synchronized(this) {
                cachedDb?.let { return it }
                val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
                val instance = FirebaseFirestore.getInstance(databaseId)
                try {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            persistentCacheSettings {
                                // Default 100 MB persistent local cache for offline continuity
                            }
                        )
                        .build()
                    instance.firestoreSettings = settings
                } catch (_: IllegalStateException) {
                    // Already configured for this process
                }
                cachedDb = instance
                return instance
            }
        }
    }
}
