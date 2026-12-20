package com.orbit.orbitlab.data

import com.google.firebase.firestore.FirebaseFirestore
import com.orbit.orbitlab.model.AppUser
import com.orbit.orbitlab.model.Status
import kotlinx.coroutines.tasks.await

class AdminRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val users = db.collection("users")

    suspend fun pendingUsers(): List<AppUser> =
        users.whereEqualTo("status", Status.PENDING).get().await()
            .toObjects(AppUser::class.java).sortedBy { it.name.lowercase() }

    suspend fun approvedUsers(): List<AppUser> =
        users.whereEqualTo("status", Status.APPROVED).get().await()
            .toObjects(AppUser::class.java).sortedBy { it.name.lowercase() }

    /** Setujui -> approved, Tolak -> rejected */
    suspend fun setStatus(uid: String, status: String) {
        users.document(uid).update("status", status).await()
    }
}
