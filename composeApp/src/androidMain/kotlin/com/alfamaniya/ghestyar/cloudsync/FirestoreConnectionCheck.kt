package com.alfamaniya.ghestyar.cloudsync

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

/**
 * Performs a minimal authenticated server round-trip without touching installment data.
 *
 * This validates Firebase Authentication + Firestore rules + network access while
 * the full, conflict-safe installment sync engine is developed separately.
 */
class FirestoreConnectionCheck(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun verify(uid: String) {
        require(uid.isNotBlank()) { "A Firebase user UID is required." }

        val accountMetadata = firestore.collection("users")
            .document(uid)
            .collection("_meta")
            .document("app")

        accountMetadata.set(
            mapOf(
                "schemaVersion" to 1L,
                "lastAuthenticatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()

        // Force a server read so an offline cache cannot be mistaken for a live connection.
        accountMetadata.get(Source.SERVER).await()
    }
}
