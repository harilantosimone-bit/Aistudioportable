package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.VibeMessage
import com.example.data.model.VibeProject
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VibeProjectRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Connexion Google requise pour accéder aux projets.")
    }

    fun observeProjects(userId: String): Flow<List<VibeProject>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session utilisateur modifiée." }
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VibeProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProject(userId: String, projectId: String): Flow<VibeProject?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session utilisateur modifiée." }
        require(projectId.isNotBlank()) { "Identifiant de projet invalide." }
        val path = "users/$uid/projects/$projectId"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("projects")
                .document(projectId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            VibeProject::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(userId: String, projectId: String): Flow<List<VibeMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session utilisateur modifiée." }
        require(projectId.isNotBlank()) { "Identifiant de projet invalide." }
        val path = "users/$uid/projects/$projectId/messages"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("projects")
                .document(projectId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VibeMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createProject(
        userId: String,
        title: String,
        description: String,
        framework: String,
        htmlCode: String,
        lastPrompt: String,
    ): Result<String> {
        var docPath = "users/$userId/projects"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session utilisateur modifiée." }
            val safeTitle = title.trim().ifEmpty { "Nouveau Vibe" }.take(80)
            val safeDesc = description.trim().take(300)
            val safeFramework = framework.trim().ifEmpty { "HTML5 + CSS + JS" }.take(40)
            val safeHtml = htmlCode.take(450_000)
            val safePrompt = lastPrompt.trim().take(2000)

            val docRef = db.collection("users").document(uid).collection("projects").document()
            docPath = docRef.path

            val payload = mapOf(
                "title" to safeTitle,
                "description" to safeDesc,
                "framework" to safeFramework,
                "htmlCode" to safeHtml,
                "lastPrompt" to safePrompt,
                "messageCount" to 0L,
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

    suspend fun updateProjectAfterAi(
        userId: String,
        projectId: String,
        title: String,
        description: String,
        framework: String,
        htmlCode: String,
        lastPrompt: String,
        messageCount: Long,
    ): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session utilisateur modifiée." }
            require(projectId.isNotBlank()) { "Identifiant de projet manquant." }

            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().ifEmpty { "Vibe App" }.take(80),
                    "description" to description.trim().take(300),
                    "framework" to framework.trim().ifEmpty { "HTML5 + CSS + JS" }.take(40),
                    "htmlCode" to htmlCode.take(450_000),
                    "lastPrompt" to lastPrompt.trim().take(2000),
                    "messageCount" to messageCount.coerceIn(0L, 10_000L),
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

    suspend fun updateProjectHtml(
        userId: String,
        projectId: String,
        htmlCode: String,
    ): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session utilisateur modifiée." }
            require(projectId.isNotBlank()) { "Identifiant de projet manquant." }

            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "htmlCode" to htmlCode.take(450_000),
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

    suspend fun renameProject(
        userId: String,
        projectId: String,
        newTitle: String,
    ): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session utilisateur modifiée." }
            val trimmed = newTitle.trim().take(80)
            require(trimmed.isNotEmpty()) { "Le nom du projet ne peut pas être vide." }

            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to trimmed,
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

    suspend fun addMessage(
        userId: String,
        projectId: String,
        role: String,
        content: String,
        codeApplied: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session utilisateur modifiée." }
            require(projectId.isNotBlank()) { "Identifiant de projet manquant." }
            require(role == VibeMessage.ROLE_USER || role == VibeMessage.ROLE_ASSISTANT) {
                "Rôle de message invalide."
            }
            val safeContent = content.trim().ifEmpty { "..." }.take(10_000)

            val docRef = db.collection("users")
                .document(uid)
                .collection("projects")
                .document(projectId)
                .collection("messages")
                .document()
            docPath = docRef.path

            docRef.set(
                mapOf(
                    "role" to role,
                    "content" to safeContent,
                    "codeApplied" to codeApplied,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(userId: String, projectId: String): Result<Unit> {
        var docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session utilisateur modifiée." }
            require(projectId.isNotBlank()) { "Identifiant de projet manquant." }

            val projectRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = projectRef.path

            val messagesSnapshot = projectRef.collection("messages").get().await()
            for (doc in messagesSnapshot.documents) {
                doc.reference.delete().await()
            }
            projectRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
