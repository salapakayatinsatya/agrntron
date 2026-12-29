package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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

class YatraRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your India plans.")

    private fun <T> observeUserCollection(
        collectionName: String,
        mapper: (List<DocumentSnapshot>) -> List<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection(collectionName)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot -> mapper(snapshot.documents) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTrips(): Flow<List<TripPlan>> =
        observeUserCollection("trips") { docs ->
            docs.mapNotNull { doc ->
                doc.toObject(TripPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeExpenses(): Flow<List<BudgetExpense>> =
        observeUserCollection("expenses") { docs ->
            docs.mapNotNull { doc ->
                doc.toObject(BudgetExpense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeGuides(): Flow<List<SavedGuide>> =
        observeUserCollection("guides") { docs ->
            docs.mapNotNull { doc ->
                doc.toObject(SavedGuide::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    suspend fun saveTrip(trip: TripPlan): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trips"
        return try {
            val uid = requireUserId()
            val cleanTitle = trip.title.trim().take(120)
            val cleanRegion = trip.region.trim().take(80)
            require(cleanTitle.isNotBlank()) { "Trip title cannot be empty." }
            require(cleanRegion.isNotBlank()) { "Region cannot be empty." }

            val colRef = db.collection("users").document(uid).collection("trips")
            val docRef = colRef.document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "region" to cleanRegion,
                "durationDays" to trip.durationDays.coerceIn(1, 30),
                "budgetLimitInr" to trip.budgetLimitInr.coerceIn(0, 10_000_000),
                "estimatedCostInr" to trip.estimatedCostInr.coerceIn(0, 10_000_000),
                "focus" to trip.focusEnum().name,
                "summary" to trip.summary.trim().take(1500),
                "youthNote" to trip.youthNote.trim().take(600),
                "itinerary" to trip.itinerary.take(40).map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateTripItinerary(tripId: String, updatedStops: List<ItineraryStop>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trips/$tripId"
        return try {
            val uid = requireUserId()
            require(tripId.isNotBlank()) { "Trip ID required." }
            val docRef = db.collection("users").document(uid).collection("trips").document(tripId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "itinerary" to updatedStops.take(40).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteTrip(tripId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trips/$tripId"
        return try {
            val uid = requireUserId()
            require(tripId.isNotBlank()) { "Trip ID required." }
            val docRef = db.collection("users").document(uid).collection("trips").document(tripId)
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

    suspend fun addExpense(
        tripId: String,
        title: String,
        category: ExpenseCategory,
        amountInr: Int,
        note: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotBlank()) { "Expense title cannot be empty." }
            require(amountInr in 1..10_000_000) { "Enter a valid amount in ₹." }

            val docRef = db.collection("users").document(uid).collection("expenses").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "tripId" to tripId.trim().take(128),
                "title" to cleanTitle,
                "category" to category.name,
                "amountInr" to amountInr,
                "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank()) { "Expense ID required." }
            val docRef = db.collection("users").document(uid).collection("expenses").document(expenseId)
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

    suspend fun saveGuide(
        title: String,
        mode: GuideMode,
        script: String,
        language: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/guides"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120).ifBlank { "${mode.label} Tip" }
            val cleanScript = script.trim().take(3000)
            require(cleanScript.isNotBlank()) { "Guide script cannot be empty." }

            val docRef = db.collection("users").document(uid).collection("guides").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "mode" to mode.name,
                "script" to cleanScript,
                "language" to language.trim().take(40).ifBlank { "English (IN)" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGuide(guideId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/guides/$guideId"
        return try {
            val uid = requireUserId()
            require(guideId.isNotBlank()) { "Guide ID required." }
            val docRef = db.collection("users").document(uid).collection("guides").document(guideId)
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
}
