package com.orbit.orbitlab.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.orbit.orbitlab.model.AppUser
import com.orbit.orbitlab.model.AttendanceSession
import com.orbit.orbitlab.model.RankItem
import kotlinx.coroutines.tasks.await

class AttendanceRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val sessions = db.collection("attendance_sessions")

    suspend fun getSessions(): List<AttendanceSession> =
        sessions.orderBy("date", Query.Direction.DESCENDING)
            .orderBy("createdAt", Query.Direction.DESCENDING)   // butuh indeks komposit (firestore.indexes.json)
            .get().await().toObjects(AttendanceSession::class.java)

    /** Simpan sesi + naikkan attendanceCount tiap anggota hadir (atomik dalam satu batch). */
    suspend fun saveSession(
        title: String, date: String, notes: String,
        documentationUrl: String, presentUids: List<String>, createdBy: String
    ) {
        val batch = db.batch()
        batch.set(
            sessions.document(),
            mapOf(
                "title" to title, "date" to date, "notes" to notes,
                "documentationUrl" to documentationUrl, "presentUids" to presentUids,
                "createdBy" to createdBy, "createdAt" to FieldValue.serverTimestamp()
            )
        )
        presentUids.forEach { uid ->
            batch.update(db.collection("users").document(uid), "attendanceCount", FieldValue.increment(1))
        }
        batch.commit().await()
    }

    /** Peringkat dihitung dari rekap sesi (sumber kebenaran), bukan dari field cache. */
    fun ranking(sessions: List<AttendanceSession>, users: List<AppUser>): List<RankItem> {
        val counts = HashMap<String, Int>()
        sessions.forEach { s -> s.presentUids.forEach { counts[it] = (counts[it] ?: 0) + 1 } }
        return users.filter { (counts[it.uid] ?: 0) > 0 }
            .map { RankItem(it.uid, it.name, counts[it.uid] ?: 0, sessions.size) }
            .sortedWith(compareByDescending<RankItem> { it.count }.thenBy { it.name.lowercase() })
            .take(10)
    }

    suspend fun updateSession(
        sessionId: String,
        title: String,
        date: String,
        notes: String,
        documentationUrl: String,
    ) {
        val map = mutableMapOf<String, Any>(
            "title" to title,
            "date" to date,
            "notes" to notes,
        )
        if (documentationUrl.isNotBlank()) {
            map["documentationUrl"] = documentationUrl
        }
        sessions.document(sessionId).update(map).await()
    }

    suspend fun deleteSession(session: AttendanceSession) {
        val batch = db.batch()
        batch.delete(sessions.document(session.id))
        session.presentUids.forEach { uid ->
            batch.update(db.collection("users").document(uid), "attendanceCount", FieldValue.increment(-1))
        }
        batch.commit().await()
    }
}
