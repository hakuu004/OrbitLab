package com.orbit.orbitlab.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.orbit.orbitlab.model.LearningModule
import kotlinx.coroutines.tasks.await

class ModuleRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val modules = db.collection("modules")

    private fun checklistDoc(uid: String, moduleId: String) =
        db.collection("user_progress").document(uid).collection("checklists").document(moduleId)

    private fun LearningModule.toMap() = mapOf(
        "title" to title,
        "category" to category,
        "order" to order,
        "summary" to summary,
        "isInitialSeed" to isInitialSeed,
        "steps" to steps.map {
            mapOf(
                "stepNumber" to it.stepNumber, "title" to it.title,
                "description" to it.description, "imageUrl" to it.imageUrl, "note" to it.note
            )
        }
    )

    suspend fun getAll(): List<LearningModule> =
        modules.orderBy("order", Query.Direction.ASCENDING).get().await()
            .toObjects(LearningModule::class.java)

    suspend fun get(id: String): LearningModule? =
        modules.document(id).get().await().toObject(LearningModule::class.java)

    /** Tambah/edit modul (set dengan id yang sama menimpa dokumen lama). */
    suspend fun save(module: LearningModule) {
        modules.document(module.id).set(module.toMap()).await()
    }

    /** Seed 8 materi + modul LAN T568B jika koleksi masih kosong (dipanggil Pengurus/Admin). */
    suspend fun seedIfEmpty() {
        if (!modules.limit(1).get().await().isEmpty) return
        val batch = db.batch()
        SeedData.allModules().forEach { batch.set(modules.document(it.id), it.toMap()) }
        batch.commit().await()
    }

    suspend fun getChecklist(uid: String, moduleId: String): Set<Int> {
        val snap = checklistDoc(uid, moduleId).get().await()
        val raw = snap.get("completedStepIds") as? List<*> ?: return emptySet()
        return raw.mapNotNull { (it as? Number)?.toInt() }.toSet()
    }

    suspend fun saveChecklist(uid: String, moduleId: String, completed: List<Int>) {
        checklistDoc(uid, moduleId).set(
            mapOf("completedStepIds" to completed.sorted(), "updatedAt" to Timestamp.now())
        ).await()
    }
}
