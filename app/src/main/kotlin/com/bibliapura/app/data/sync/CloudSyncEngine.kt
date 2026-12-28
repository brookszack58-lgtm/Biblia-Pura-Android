package com.bibliapura.app.data.sync

import android.content.Context
import com.bibliapura.app.data.db.UserStudyDatabaseHelper
import com.bibliapura.app.model.FavoriteItem
import com.bibliapura.app.model.HighlightItem
import com.bibliapura.app.model.LOCAL_GUEST_UID
import com.bibliapura.app.model.NoteItem
import com.bibliapura.app.model.ReadingPreferences
import com.bibliapura.app.model.SyncState
import com.bibliapura.app.model.SyncStatusSummary
import com.bibliapura.app.model.UserAccount
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Offline-first bidirectional synchronization engine backed by local SQLite (WAL) +
 * Firebase Authentication and Cloud Firestore.
 *
 * Sync strategy:
 * - Every mutation writes immediately to local SQLite with sync_state = PENDING_UPSERT / PENDING_DELETE.
 * - Soft deletes use `deleted_at` tombstones so deletions propagate cleanly across devices.
 * - Conflicts resolve deterministically via Last-Write-Wins (LWW) comparing `updatedAt` epoch millis.
 * - When `google-services.json` is not bundled yet, the app continues operating 100% locally
 *   with zero errors and clearly reports local-only status.
 */
class CloudSyncEngine(
    private val context: Context,
    private val userDb: UserStudyDatabaseHelper,
) {
    val isFirebaseReady: Boolean
        get() = try {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }

    fun currentStatus(isSyncing: Boolean = false, overrideMessage: String? = null): SyncStatusSummary {
        val (account, lastSynced) = userDb.getAccount()
        val pending = userDb.countPendingChanges(account.uid)
        val cloudReady = isFirebaseReady
        val msg = overrideMessage ?: when {
            isSyncing -> "Sincronizando estudio con la nube…"
            cloudReady && account.isCloudSignedIn && pending == 0 ->
                "Todo sincronizado en la nube (${account.email ?: account.displayName})"
            cloudReady && account.isCloudSignedIn ->
                "$pending cambio(s) pendientes por subir"
            cloudReady ->
                "Guardado local activo · Inicia sesión para respaldar en la nube"
            else ->
                "Almacenamiento local SQLite activo (100% sin conexión)"
        }
        return SyncStatusSummary(
            isCloudConfigured = cloudReady,
            isSyncing = isSyncing,
            pendingChangesCount = pending,
            lastSyncedAt = lastSynced,
            statusMessage = msg,
        )
    }

    suspend fun signInWithEmail(email: String, password: String): Result<UserAccount> = withContext(Dispatchers.IO) {
        if (!isFirebaseReady) {
            return@withContext Result.failure(
                IllegalStateException("Agrega google-services.json de tu proyecto Firebase para activar la sincronización en la nube."),
            )
        }
        runCatching {
            val auth = FirebaseAuth.getInstance()
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: error("No se pudo obtener la sesión del usuario.")
            val account = UserAccount(
                uid = user.uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
                email = user.email,
                isCloudSignedIn = true,
            )
            userDb.saveAccount(account, migrateFromGuest = true)
            account
        }
    }

    suspend fun registerWithEmail(displayName: String, email: String, password: String): Result<UserAccount> =
        withContext(Dispatchers.IO) {
            if (!isFirebaseReady) {
                return@withContext Result.failure(
                    IllegalStateException("Agrega google-services.json de tu proyecto Firebase para crear cuentas sincronizadas en la nube."),
                )
            }
            runCatching {
                val auth = FirebaseAuth.getInstance()
                val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
                val user = result.user ?: error("No se pudo crear la cuenta.")
                if (displayName.isNotBlank()) {
                    val update = UserProfileChangeRequest.Builder()
                        .setDisplayName(displayName.trim())
                        .build()
                    user.updateProfile(update).await()
                }
                val account = UserAccount(
                    uid = user.uid,
                    displayName = displayName.trim().ifBlank { email.substringBefore("@") },
                    email = user.email,
                    isCloudSignedIn = true,
                )
                userDb.saveAccount(account, migrateFromGuest = true)
                account
            }
        }

    suspend fun updateLocalDisplayName(newName: String): UserAccount = withContext(Dispatchers.IO) {
        val (cur, _) = userDb.getAccount()
        val updated = cur.copy(displayName = newName.trim().ifBlank { "Lector Local" })
        userDb.saveAccount(updated, migrateFromGuest = false)
        updated
    }

    suspend fun signOutToLocal(): UserAccount = withContext(Dispatchers.IO) {
        if (isFirebaseReady) {
            runCatching { FirebaseAuth.getInstance().signOut() }
        }
        val local = UserAccount(
            uid = LOCAL_GUEST_UID,
            displayName = "Lector Local",
            email = null,
            isCloudSignedIn = false,
        )
        userDb.saveAccount(local, migrateFromGuest = false)
        local
    }

    /**
     * Bidirectional sync:
     * 1. Push dirty local favorites, highlights, notes, and preferences (batch upsert/tombstone).
     * 2. Pull remote collections under `users/{uid}/...` and merge using Last-Write-Wins (`updatedAt`).
     */
    suspend fun syncNow(): Result<SyncStatusSummary> = withContext(Dispatchers.IO) {
        val (account, _) = userDb.getAccount()
        if (!isFirebaseReady) {
            return@withContext Result.success(
                currentStatus(
                    overrideMessage = "Modo local activo · Tus datos están seguros en SQLite (agrega google-services.json para nube)",
                ),
            )
        }
        val firebaseUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        if (!account.isCloudSignedIn || firebaseUser == null) {
            return@withContext Result.success(
                currentStatus(overrideMessage = "Inicia sesión para sincronizar entre dispositivos"),
            )
        }

        runCatching {
            val uid = firebaseUser.uid
            val firestore = FirebaseFirestore.getInstance()
            val userRoot = firestore.collection("users").document(uid)

            // --- 1. PUSH LOCAL OUTBOX ---
            for (fav in userDb.getDirtyFavorites(uid)) {
                val docId = fav.verseKey.replace(":", "_")
                val data = mapOf(
                    "verseKey" to fav.verseKey,
                    "bookId" to fav.bookId,
                    "chapter" to fav.chapter,
                    "verse" to fav.verse,
                    "createdAt" to fav.createdAt,
                    "updatedAt" to fav.updatedAt,
                    "deletedAt" to fav.deletedAt,
                )
                userRoot.collection("favorites").document(docId).set(data, SetOptions.merge()).await()
                userDb.markFavoriteSynced(uid, fav.verseKey)
            }

            for (hl in userDb.getDirtyHighlights(uid)) {
                val docId = hl.verseKey.replace(":", "_")
                val data = mapOf(
                    "verseKey" to hl.verseKey,
                    "bookId" to hl.bookId,
                    "chapter" to hl.chapter,
                    "verse" to hl.verse,
                    "colorKey" to hl.colorKey,
                    "createdAt" to hl.createdAt,
                    "updatedAt" to hl.updatedAt,
                    "deletedAt" to hl.deletedAt,
                )
                userRoot.collection("highlights").document(docId).set(data, SetOptions.merge()).await()
                userDb.markHighlightSynced(uid, hl.verseKey)
            }

            for (note in userDb.getDirtyNotes(uid)) {
                val data = mapOf(
                    "id" to note.id,
                    "verseKey" to note.verseKey,
                    "bookId" to note.bookId,
                    "chapter" to note.chapter,
                    "verse" to note.verse,
                    "content" to note.content,
                    "createdAt" to note.createdAt,
                    "updatedAt" to note.updatedAt,
                    "deletedAt" to note.deletedAt,
                )
                userRoot.collection("notes").document(note.id).set(data, SetOptions.merge()).await()
                userDb.markNoteSynced(note.id)
            }

            val prefs = userDb.getPreferences(uid)
            if (prefs.syncState != SyncState.SYNCED.code) {
                val data = mapOf(
                    "bookId" to prefs.bookId,
                    "chapter" to prefs.chapter,
                    "verse" to prefs.verse,
                    "fontSizeSp" to prefs.fontSizeSp.toDouble(),
                    "themeKey" to prefs.themeKey,
                    "showManuscriptNotes" to prefs.showManuscriptNotes,
                    "updatedAt" to prefs.updatedAt,
                )
                userRoot.collection("preferences").document("reading").set(data, SetOptions.merge()).await()
                userDb.savePreferences(prefs.copy(syncState = SyncState.SYNCED.code), markDirty = false)
            }

            // --- 2. PULL & LAST-WRITE-WINS MERGE ---
            val remoteFavs = userRoot.collection("favorites").get().await()
            for (doc in remoteFavs.documents) {
                val verseKey = doc.getString("verseKey") ?: continue
                userDb.upsertFavoriteFromRemote(
                    FavoriteItem(
                        verseKey = verseKey,
                        ownerUid = uid,
                        bookId = (doc.getLong("bookId") ?: 1L).toInt(),
                        chapter = (doc.getLong("chapter") ?: 1L).toInt(),
                        verse = (doc.getLong("verse") ?: 1L).toInt(),
                        createdAt = doc.getLong("createdAt") ?: 0L,
                        updatedAt = doc.getLong("updatedAt") ?: 0L,
                        deletedAt = doc.getLong("deletedAt"),
                        syncState = SyncState.SYNCED.code,
                    ),
                )
            }

            val remoteHighlights = userRoot.collection("highlights").get().await()
            for (doc in remoteHighlights.documents) {
                val verseKey = doc.getString("verseKey") ?: continue
                userDb.upsertHighlightFromRemote(
                    HighlightItem(
                        verseKey = verseKey,
                        ownerUid = uid,
                        bookId = (doc.getLong("bookId") ?: 1L).toInt(),
                        chapter = (doc.getLong("chapter") ?: 1L).toInt(),
                        verse = (doc.getLong("verse") ?: 1L).toInt(),
                        colorKey = doc.getString("colorKey") ?: "amber",
                        createdAt = doc.getLong("createdAt") ?: 0L,
                        updatedAt = doc.getLong("updatedAt") ?: 0L,
                        deletedAt = doc.getLong("deletedAt"),
                        syncState = SyncState.SYNCED.code,
                    ),
                )
            }

            val remoteNotes = userRoot.collection("notes").get().await()
            for (doc in remoteNotes.documents) {
                val id = doc.getString("id") ?: doc.id
                val verseKey = doc.getString("verseKey") ?: continue
                userDb.upsertNoteFromRemote(
                    NoteItem(
                        id = id,
                        verseKey = verseKey,
                        ownerUid = uid,
                        bookId = (doc.getLong("bookId") ?: 1L).toInt(),
                        chapter = (doc.getLong("chapter") ?: 1L).toInt(),
                        verse = (doc.getLong("verse") ?: 1L).toInt(),
                        content = doc.getString("content") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L,
                        updatedAt = doc.getLong("updatedAt") ?: 0L,
                        deletedAt = doc.getLong("deletedAt"),
                        syncState = SyncState.SYNCED.code,
                    ),
                )
            }

            val remotePref = userRoot.collection("preferences").document("reading").get().await()
            if (remotePref.exists()) {
                val remoteUpdated = remotePref.getLong("updatedAt") ?: 0L
                val localPrefs = userDb.getPreferences(uid)
                if (remoteUpdated > localPrefs.updatedAt) {
                    val remoteTheme = remotePref.getString("themeKey") ?: "light"
                    userDb.savePreferences(
                        ReadingPreferences(
                            ownerUid = uid,
                            bookId = (remotePref.getLong("bookId") ?: 1L).toInt(),
                            chapter = (remotePref.getLong("chapter") ?: 1L).toInt(),
                            verse = (remotePref.getLong("verse") ?: 1L).toInt(),
                            fontSizeSp = (remotePref.getDouble("fontSizeSp") ?: 19.0).toFloat(),
                            themeKey = remoteTheme,
                            paletteKey = localPrefs.paletteKey,
                            isDarkMode = remoteTheme == "dark",
                            showManuscriptNotes = remotePref.getBoolean("showManuscriptNotes") ?: true,
                            updatedAt = remoteUpdated,
                            syncState = SyncState.SYNCED.code,
                        ),
                        markDirty = false,
                    )
                }
            }

            val now = System.currentTimeMillis()
            userDb.updateLastSyncedAt(now)
            currentStatus(overrideMessage = "Sincronización completada con éxito")
        }
    }
}
