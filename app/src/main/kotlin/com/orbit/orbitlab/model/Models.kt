package com.orbit.orbitlab.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName

object Role {
    const val ANGGOTA = "anggota"
    const val PENGURUS = "pengurus"
    const val ADMIN = "admin"
}

object Status {
    const val PENDING = "pending"
    const val APPROVED = "approved"
    const val REJECTED = "rejected"
}

/** users/{uid} */
data class AppUser(
    @DocumentId val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = Role.ANGGOTA,
    val status: String = Status.PENDING,
    val photoUrl: String = "",
    val attendanceCount: Long = 0,
    val createdAt: Timestamp? = null
) {
    @get:Exclude val isStaff: Boolean get() = role == Role.PENGURUS || role == Role.ADMIN
}

/** Elemen array modules/{id}.steps[] */
data class ModuleStep(
    val stepNumber: Int = 0,
    val title: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val note: String = ""
)

/** modules/{moduleId} */
data class LearningModule(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "teori",        // "teori" | "praktikum"
    val order: Int = 0,
    val summary: String = "",
    @get:PropertyName("isInitialSeed") @set:PropertyName("isInitialSeed")
    var isInitialSeed: Boolean = false,
    val steps: List<ModuleStep> = emptyList()
) {
    @get:Exclude val hasSteps: Boolean get() = steps.isNotEmpty()
}

/** attendance_sessions/{sessionId} */
data class AttendanceSession(
    @DocumentId val id: String = "",
    val title: String = "",
    val date: String = "",                  // yyyy-MM-dd
    val notes: String = "",
    val documentationUrl: String = "",
    val presentUids: List<String> = emptyList(),
    val createdBy: String = "",
    val createdAt: Timestamp? = null
)

/** chats/{messageId} */
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = Role.ANGGOTA,
    val senderPhotoUrl: String = "",
    val message: String = "",
    val createdAt: Timestamp? = null
)

/** Baris peringkat anggota teraktif (hasil hitung, bukan dokumen). */
data class RankItem(val uid: String, val name: String, val count: Int, val totalSessions: Int)
