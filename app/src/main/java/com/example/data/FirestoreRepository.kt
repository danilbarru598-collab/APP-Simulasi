package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CircuitCategory
import com.example.model.CircuitComponent
import com.example.model.WireConnection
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

class FirestoreRepository(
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
      ?: throw IllegalStateException("Pengguna harus masuk dengan Google sebelum mengakses Firestore.")
  }

  fun observeCircuits(userId: String): Flow<List<SavedCircuitDoc>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "UID pengguna tidak cocok." }
    val path = "users/$uid/circuits"
    emitAll(
      db.collection("users").document(uid).collection("circuits")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            SavedCircuitDoc::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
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

  fun observeLabProgress(userId: String): Flow<List<SavedLabProgressDoc>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "UID pengguna tidak cocok." }
    val path = "users/$uid/labProgress"
    emitAll(
      db.collection("users").document(uid).collection("labProgress")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            SavedLabProgressDoc::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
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

  suspend fun saveCircuit(
    existingId: String?,
    title: String,
    description: String,
    category: CircuitCategory,
    components: List<CircuitComponent>,
    wires: List<WireConnection>,
  ): Result<String> {
    val cleanTitle = title.trim().take(60)
    val cleanDesc = description.trim().take(200)
    val boundedComponents = components.take(50).map { SavedComponentItem.fromDomain(it).toMap() }
    val boundedWires = wires.take(150).map { SavedWireItem.fromDomain(it).toMap() }
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/circuits"

    return try {
      require(cleanTitle.isNotEmpty()) { "Judul rangkaian tidak boleh kosong." }
      val uid = requireUserId()
      val colRef = db.collection("users").document(uid).collection("circuits")

      if (existingId.isNullOrBlank()) {
        val docRef = colRef.document()
        docPath = docRef.path
        val payload = mapOf(
          "userId" to uid,
          "title" to cleanTitle,
          "description" to cleanDesc,
          "category" to category.name,
          "componentCount" to boundedComponents.size.toLong(),
          "wireCount" to boundedWires.size.toLong(),
          "components" to boundedComponents,
          "wires" to boundedWires,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
        Result.success(docRef.id)
      } else {
        require(existingId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "ID rangkaian tidak valid." }
        val docRef = colRef.document(existingId)
        docPath = docRef.path
        val updates = mapOf(
          "title" to cleanTitle,
          "description" to cleanDesc,
          "category" to category.name,
          "componentCount" to boundedComponents.size.toLong(),
          "wireCount" to boundedWires.size.toLong(),
          "components" to boundedComponents,
          "wires" to boundedWires,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.update(updates).await()
        Result.success(existingId)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val op = if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
      handleFirestoreError(e, op, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteCircuit(circuitId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/circuits/$circuitId"
    return try {
      require(circuitId.isNotBlank() && circuitId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
        "ID rangkaian tidak valid."
      }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("circuits").document(circuitId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun recordLabAttempt(
    labId: String,
    passed: Boolean,
    score: Int,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/labProgress/$labId"
    return try {
      require(labId.isNotBlank() && labId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
        "ID lab tidak valid."
      }
      val boundedScore = score.coerceIn(0, 100).toLong()
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("labProgress").document(labId)
      docPath = docRef.path

      val existingSnap = docRef.get().await()
      if (existingSnap.exists()) {
        val prevCompleted = existingSnap.getBoolean("completed") ?: false
        val prevScore = existingSnap.getLong("score") ?: 0L
        val prevAttempts = existingSnap.getLong("attempts") ?: 0L
        val nextAttempts = (prevAttempts + 1L).coerceIn(1L, 1000L)
        docRef.update(
          mapOf(
            "completed" to (prevCompleted || passed),
            "score" to maxOf(prevScore, boundedScore),
            "attempts" to nextAttempts,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "labId" to labId,
            "completed" to passed,
            "score" to boundedScore,
            "attempts" to 1L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }
}
