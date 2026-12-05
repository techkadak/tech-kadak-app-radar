package com.techkadak.appradar.data.remote

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.techkadak.appradar.BuildConfig
import com.techkadak.appradar.data.model.ReviewEntity
import com.techkadak.appradar.data.model.UserProfile
import kotlinx.coroutines.tasks.await

class FirebaseBridge(private val context: Context) {

    val isEnabled: Boolean
        get() = BuildConfig.FIREBASE_ENABLED && runCatching {
            FirebaseApp.getApps(context).isNotEmpty()
        }.getOrDefault(false)

    private fun authOrNull(): FirebaseAuth? = if (isEnabled) {
        runCatching { FirebaseAuth.getInstance() }.getOrNull()
    } else null

    private fun dbOrNull(): FirebaseFirestore? = if (isEnabled) {
        runCatching { FirebaseFirestore.getInstance() }.getOrNull()
    } else null

    fun currentUser(): UserProfile? {
        val u = authOrNull()?.currentUser ?: return null
        return UserProfile(
            isSignedIn = true,
            uid = u.uid,
            displayName = u.displayName?.takeIf { it.isNotBlank() } ?: (u.email?.substringBefore("@") ?: "TechKadak User"),
            email = u.email ?: "",
            provider = if (u.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }) "google" else "email"
        )
    }

    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> = runCatching {
        val auth = authOrNull() ?: error("Firebase is not configured in this build. Continue in Guest Mode or add google-services.json.")
        val res = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val u = res.user ?: error("Sign-in succeeded without user record.")
        UserProfile(
            isSignedIn = true,
            uid = u.uid,
            displayName = u.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
            email = u.email ?: email,
            provider = "email"
        )
    }

    suspend fun registerWithEmail(displayName: String, email: String, password: String): Result<UserProfile> = runCatching {
        val auth = authOrNull() ?: error("Firebase is not configured in this build. Continue in Guest Mode or add google-services.json.")
        val res = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val u = res.user ?: error("Registration succeeded without user record.")
        val req = UserProfileChangeRequest.Builder().setDisplayName(displayName.trim()).build()
        runCatching { u.updateProfile(req).await() }
        UserProfile(
            isSignedIn = true,
            uid = u.uid,
            displayName = displayName.trim().ifBlank { email.substringBefore("@") },
            email = u.email ?: email,
            provider = "email"
        )
    }

    suspend fun signInWithGoogleIdToken(idToken: String): Result<UserProfile> = runCatching {
        val auth = authOrNull() ?: error("Firebase is not configured in this build.")
        val cred = GoogleAuthProvider.getCredential(idToken, null)
        val res = auth.signInWithCredential(cred).await()
        val u = res.user ?: error("Google Sign-In returned empty user.")
        UserProfile(
            isSignedIn = true,
            uid = u.uid,
            displayName = u.displayName ?: "TechKadak User",
            email = u.email ?: "",
            provider = "google"
        )
    }

    fun signOut() {
        runCatching { authOrNull()?.signOut() }
    }

    suspend fun deleteAccount(): Result<Unit> = runCatching {
        val auth = authOrNull()
        val user = auth?.currentUser
        if (user != null) {
            runCatching {
                dbOrNull()?.collection("appradar_users")?.document(user.uid)?.delete()?.await()
            }
            user.delete().await()
        }
    }

    suspend fun syncReviewToFirestore(review: ReviewEntity): Boolean {
        val db = dbOrNull() ?: return false
        return runCatching {
            val payload = hashMapOf(
                "id" to review.id,
                "appId" to review.appId,
                "authorId" to review.authorId,
                "authorName" to review.authorName,
                "rating" to review.rating,
                "comment" to review.comment,
                "helpfulCount" to review.helpfulCount,
                "reported" to review.reported,
                "createdAt" to review.createdAt,
                "updatedAt" to review.updatedAt
            )
            db.collection("appradar_reviews").document(review.id).set(payload, SetOptions.merge()).await()
            true
        }.getOrDefault(false)
    }

    suspend fun fetchFirestoreReviews(appId: String): List<ReviewEntity> {
        val db = dbOrNull() ?: return emptyList()
        return runCatching {
            val snap = db.collection("appradar_reviews")
                .whereEqualTo("appId", appId)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val comment = doc.getString("comment") ?: return@mapNotNull null
                ReviewEntity(
                    id = doc.getString("id") ?: doc.id,
                    appId = doc.getString("appId") ?: appId,
                    authorId = doc.getString("authorId") ?: "anon",
                    authorName = doc.getString("authorName") ?: "Community User",
                    rating = (doc.getLong("rating") ?: 5L).toInt().coerceIn(1, 5),
                    comment = comment,
                    helpfulCount = (doc.getLong("helpfulCount") ?: 0L).toInt(),
                    reported = doc.getBoolean("reported") ?: false,
                    syncedToCloud = true,
                    createdAt = doc.getString("createdAt") ?: "",
                    updatedAt = doc.getString("updatedAt") ?: ""
                )
            }
        }.getOrDefault(emptyList())
    }
}
