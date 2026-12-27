package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.NoteItem
import com.example.domain.UserProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FilizRepository(private val db: FirebaseFirestore) {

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

    fun observeNotes(expectedUserId: String): Flow<List<NoteItem>> = flow {
        val uid = expectedUserId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/notes"
        val query = db.collection("users").document(uid)
            .collection("notes")
            .orderBy("createdAt", Query.Direction.DESCENDING)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            NoteItem::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }.sortedByDescending { it.sortKeyMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) {
                        throw error
                    }
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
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
                val nowMs = System.currentTimeMillis()
                docRef.set(UserProgress(streakStartAt = nowMs).toFirestorePayload()).await()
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

    suspend fun updateFavoriteTips(favoriteTipIds: List<Int>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val safe = favoriteTipIds
                .filter { it in 0..UserProgress.MAX_TIP_ID }
                .distinct()
                .sorted()
                .take(UserProgress.MAX_FAVORITE_TIPS)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "favoriteTipIds" to safe,
                        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveNote(note: NoteItem): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("notes")
            if (note.id.isBlank()) {
                val newRef = col.document()
                path = "users/$uid/notes/${newRef.id}"
                newRef.set(note.toCreatePayload()).await()
            } else {
                path = "users/$uid/notes/${note.id}"
                col.document(note.id).update(note.toUpdatePayload()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/notes/$noteId"
            db.collection("users").document(uid)
                .collection("notes").document(noteId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Server-verified deletion of all user subcollection documents (chunked batches of 400)
     * followed by the parent users/{uid} document. Must be awaited before FirebaseUser.delete().
     */
    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
            val userDocRef = db.collection("users").document(uid)
            val notesSnapshot = userDocRef.collection("notes").get(Source.SERVER).await()

            notesSnapshot.documents.chunked(DELETE_BATCH_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }

            userDocRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        private const val DELETE_BATCH_LIMIT = 400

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
                                // Persistent offline cache per process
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
