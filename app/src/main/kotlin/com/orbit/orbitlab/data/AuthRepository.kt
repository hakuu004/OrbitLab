package com.orbit.orbitlab.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.orbit.orbitlab.model.AppUser
import com.orbit.orbitlab.model.Status
import kotlinx.coroutines.tasks.await

class AccountStatusException(val status: String) : Exception("Status akun: $status")

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun isLoggedIn() = auth.currentUser != null

    /** Registrasi: status awal selalu pending. Setelah dibuat, user di-sign-out sampai disetujui Admin. */
    suspend fun register(name: String, email: String, password: String, role: String) {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid = result.user!!.uid
        db.collection("users").document(uid).set(
            mapOf(
                "name" to name,
                "email" to email,
                "role" to role,
                "status" to Status.PENDING,
                "attendanceCount" to 0,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        auth.signOut()
    }

    /** Login + validasi status. pending/rejected -> sign-out & AccountStatusException. */
    suspend fun login(email: String, password: String): AppUser {
        auth.signInWithEmailAndPassword(email, password).await()
        val user = fetchCurrentUser()
        if (user == null) {
            auth.signOut()
            throw IllegalStateException("Data akun tidak ditemukan.")
        }
        if (user.status != Status.APPROVED) {
            auth.signOut()
            throw AccountStatusException(user.status)
        }
        return user
    }

    suspend fun fetchCurrentUser(): AppUser? {
        val uid = auth.currentUser?.uid ?: return null
        return db.collection("users").document(uid).get().await().toObject(AppUser::class.java)
    }

    suspend fun updatePhotoUrl(uid: String, photoUrl: String) {
        db.collection("users").document(uid).update("photoUrl", photoUrl).await()
    }

    fun logout() = auth.signOut()
}
