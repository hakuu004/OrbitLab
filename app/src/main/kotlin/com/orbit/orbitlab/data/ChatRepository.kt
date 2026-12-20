package com.orbit.orbitlab.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.orbit.orbitlab.model.AppUser
import com.orbit.orbitlab.model.ChatMessage
import java.util.Date
import kotlinx.coroutines.tasks.await

class ChatRepository(db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val chats = db.collection("chats")

    /** Real-time listener; filter pesan 3 hari terakhir. */
    fun listen(onChange: (List<ChatMessage>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration {
        val threeDaysAgo = Timestamp(Date(System.currentTimeMillis() - (3L * 24 * 60 * 60 * 1000)))
        return chats
            .whereGreaterThanOrEqualTo("createdAt", threeDaysAgo)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(100)
            .addSnapshotListener { snap, e ->
                if (e != null) {
                    onError(e)
                    return@addSnapshotListener
                }
                val messages = snap?.documents?.mapNotNull { d: DocumentSnapshot ->
                    d.toObject(ChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                onChange(messages)
            }
    }

    suspend fun send(user: AppUser, text: String) {
        chats.add(
            mapOf(
                "senderUid" to user.uid,
                "senderName" to user.name,
                "senderRole" to user.role,
                "senderPhotoUrl" to user.photoUrl,
                "message" to text,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun deleteMessage(id: String) {
        if (id.isNotBlank()) {
            chats.document(id).delete().await()
        }
    }

    suspend fun clearAllMessages() {
        val docs = chats.get().await()
        if (!docs.isEmpty) {
            val batch = chats.firestore.batch()
            docs.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    suspend fun deleteOldMessages() {
        val threeDaysAgo = Timestamp(Date(System.currentTimeMillis() - (3L * 24 * 60 * 60 * 1000)))
        val oldDocs = chats.whereLessThan("createdAt", threeDaysAgo).get().await()
        if (!oldDocs.isEmpty) {
            val batch = chats.firestore.batch()
            oldDocs.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }
}
