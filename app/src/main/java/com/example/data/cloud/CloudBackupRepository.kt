package com.example.data.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.local.ObsessRepository
import com.example.data.model.Rank
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

@Keep
@IgnoreExtraProperties
data class CloudBackupSummary(
    val taskCount: Long = 0L,
    val entryCount: Long = 0L,
    val photoCount: Long = 0L,
    val currentStreak: Long = 0L,
    val highestRank: String = Rank.UNRANKED.name
)

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class CloudBackupRepository(
    private val context: Context,
    private val localRepository: ObsessRepository,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    ),
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before syncing backups.")

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun attemptSilentSignIn(activityContext: Context): Boolean {
        if (auth.currentUser != null) return true
        val activity = activityContext.findActivity() ?: return false
        val clientId = try {
            activityContext.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return false
        }
        val credentialManager = CredentialManager.create(activityContext)
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                true
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
        val activity = activityContext.findActivity()
            ?: return Result.failure(IllegalStateException("Unable to open Google Sign-In without an Activity."))
        val clientId = try {
            activityContext.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return Result.failure(IllegalStateException("Google Sign-In configuration missing."))
        }
        val credentialManager = CredentialManager.create(activityContext)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
        return try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val res = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                val user = res.user ?: return Result.failure(IllegalStateException("Sign-in succeeded without a user."))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type received."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    suspend fun signOut(activityContext: Context) {
        val credentialManager = CredentialManager.create(activityContext)
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    suspend fun uploadEncryptedBackup(passphrase: String): Result<String> {
        var path = "users/unauthenticated/backups/latest"
        return try {
            val uid = requireUserId()
            if (passphrase.length < 6) {
                return Result.failure(IllegalArgumentException("Use a backup passphrase of at least 6 characters."))
            }

            val streak = localRepository.computeAndPersistStreak()
            val backupJson = localRepository.exportBackupJson()
            val tasksCount = backupJson.optJSONArray("tasks")?.length() ?: 0
            val entries = localRepository.dailyEntryDao.getAllEntries()
            val photoEntries = entries.filter { !it.photoPath.isNullOrBlank() && File(it.photoPath).exists() }

            val encryptedSnapshot = withContext(Dispatchers.Default) {
                CryptoHelper.encrypt(backupJson.toString().toByteArray(Charsets.UTF_8), passphrase)
            }

            // Upload encrypted snapshot under users/{uid}/backups/latest
            path = "users/$uid/backups/latest"
            val backupRef = db.collection("users").document(uid).collection("backups").document("latest")
            val existingSnap = backupRef.get().await()
            if (existingSnap.exists()) {
                backupRef.update(
                    mapOf(
                        "version" to 1,
                        "saltBase64" to encryptedSnapshot.saltBase64,
                        "ivBase64" to encryptedSnapshot.ivBase64,
                        "cipherBase64" to encryptedSnapshot.cipherBase64,
                        "taskCount" to tasksCount,
                        "entryCount" to entries.size,
                        "photoCount" to photoEntries.size,
                        "currentStreak" to streak.currentStreak,
                        "highestRank" to streak.highestRank.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                backupRef.set(
                    mapOf(
                        "userId" to uid,
                        "version" to 1,
                        "saltBase64" to encryptedSnapshot.saltBase64,
                        "ivBase64" to encryptedSnapshot.ivBase64,
                        "cipherBase64" to encryptedSnapshot.cipherBase64,
                        "taskCount" to tasksCount,
                        "entryCount" to entries.size,
                        "photoCount" to photoEntries.size,
                        "currentStreak" to streak.currentStreak,
                        "highestRank" to streak.highestRank.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Upload compressed & encrypted photo proofs separately (respecting Firestore 1MB limit)
            var uploadedPhotos = 0
            for (entry in photoEntries.take(60)) {
                val file = File(entry.photoPath ?: continue)
                if (!file.exists()) continue
                val compressedBytes = withContext(Dispatchers.IO) { compressForCloud(file) } ?: continue
                val encPhoto = withContext(Dispatchers.Default) {
                    CryptoHelper.encrypt(compressedBytes, passphrase)
                }
                if (encPhoto.cipherBase64.length > 780_000) continue
                path = "users/$uid/photo_backups/${entry.dateKey}"
                val photoRef = db.collection("users").document(uid)
                    .collection("photo_backups").document(entry.dateKey)
                val photoExists = photoRef.get().await().exists()
                if (photoExists) {
                    photoRef.update(
                        mapOf(
                            "saltBase64" to encPhoto.saltBase64,
                            "ivBase64" to encPhoto.ivBase64,
                            "cipherBase64" to encPhoto.cipherBase64,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    photoRef.set(
                        mapOf(
                            "userId" to uid,
                            "dateKey" to entry.dateKey,
                            "saltBase64" to encPhoto.saltBase64,
                            "ivBase64" to encPhoto.ivBase64,
                            "cipherBase64" to encPhoto.cipherBase64,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                uploadedPhotos++
            }

            val summary = "$tasksCount tasks, ${entries.size} days, $uploadedPhotos encrypted photos synced."
            localRepository.preferencesStore.setLastBackup(System.currentTimeMillis(), summary)
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreEncryptedBackup(passphrase: String): Result<String> {
        var path = "users/unauthenticated/backups/latest"
        return try {
            val uid = requireUserId()
            path = "users/$uid/backups/latest"
            val snap = db.collection("users").document(uid)
                .collection("backups").document("latest")
                .get()
                .await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("No encrypted cloud backup found for this account."))
            }

            val encPayload = EncryptedPayload(
                saltBase64 = snap.getString("saltBase64") ?: "",
                ivBase64 = snap.getString("ivBase64") ?: "",
                cipherBase64 = snap.getString("cipherBase64") ?: ""
            )
            val plainBytes = withContext(Dispatchers.Default) {
                CryptoHelper.decrypt(encPayload, passphrase)
            }
            val rootJson = JSONObject(String(plainBytes, Charsets.UTF_8))

            path = "users/$uid/photo_backups"
            val photoSnaps = db.collection("users").document(uid)
                .collection("photo_backups")
                .get()
                .await()

            val restoredPhotos = mutableMapOf<String, String>()
            for (doc in photoSnaps.documents) {
                val dateKey = doc.getString("dateKey") ?: doc.id
                val salt = doc.getString("saltBase64") ?: continue
                val iv = doc.getString("ivBase64") ?: continue
                val cipher = doc.getString("cipherBase64") ?: continue
                runCatching {
                    val jpegBytes = withContext(Dispatchers.Default) {
                        CryptoHelper.decrypt(EncryptedPayload(salt, iv, cipher), passphrase)
                    }
                    val target = localRepository.proofPhotoFile(dateKey)
                    withContext(Dispatchers.IO) { target.writeBytes(jpegBytes) }
                    restoredPhotos[dateKey] = target.absolutePath
                }
            }

            localRepository.importBackupJson(rootJson, restoredPhotos)
            val taskCount = (snap.getLong("taskCount") ?: 0L).toInt()
            val summary = "Restored $taskCount tasks and ${restoredPhotos.size} photos."
            localRepository.preferencesStore.setLastBackup(System.currentTimeMillis(), summary)
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: javax.crypto.AEADBadTagException) {
            Result.failure(IllegalArgumentException("Incorrect passphrase — backup could not be decrypted."))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchBackupMetadata(): CloudBackupSummary? {
        val uid = auth.currentUser?.uid ?: return null
        val path = "users/$uid/backups/latest"
        return try {
            val snap = db.collection("users").document(uid)
                .collection("backups").document("latest")
                .get()
                .await()
            if (!snap.exists()) return null
            CloudBackupSummary(
                taskCount = snap.getLong("taskCount") ?: 0L,
                entryCount = snap.getLong("entryCount") ?: 0L,
                photoCount = snap.getLong("photoCount") ?: 0L,
                currentStreak = snap.getLong("currentStreak") ?: 0L,
                highestRank = snap.getString("highestRank") ?: Rank.UNRANKED.name
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    private fun compressForCloud(file: File): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 960 || bounds.outHeight / sample > 1280) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 72, out)
        bmp.recycle()
        return out.toByteArray()
    }
}
