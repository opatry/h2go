/*
 * Copyright (c) 2025 Olivier Patry
 *
 * Permission is hereby granted, free of charge, to any person obtaining
 * a copy of this software and associated documentation files (the "Software"),
 * to deal in the Software without restriction, including without limitation
 * the rights to use, copy, modify, merge, publish, distribute, sublicense,
 * and/or sell copies of the Software, and to permit persons to whom the Software
 * is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES
 * OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY
 * CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
 * TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE
 * OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package net.opatry.h2go.app.data.sync.firebase

import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import kotlinx.datetime.LocalDate
import net.opatry.h2go.app.data.sync.SyncDocumentCodec
import net.opatry.h2go.app.data.sync.SyncDocumentCodec.SERVER_UPDATED_AT_FIELD
import net.opatry.h2go.app.data.sync.overlapStart
import net.opatry.h2go.app.data.sync.syncExceptionOf
import net.opatry.h2go.sync.domain.PullResult
import net.opatry.h2go.sync.domain.SyncAccounts
import net.opatry.h2go.sync.domain.SyncBatch
import net.opatry.h2go.sync.domain.SyncException
import net.opatry.h2go.sync.domain.SyncMerge
import net.opatry.h2go.sync.domain.SyncRemote
import net.opatry.h2go.sync.domain.SyncedDay
import net.opatry.h2go.sync.domain.SyncedSettings

/**
 * Keeps the days and settings in Cloud Firestore, under `users/{uid}`: one document per day, and one for the settings.
 * Each push merges in a transaction with the stored document, so a change written by another device is never lost.
 */
internal class FirestoreSyncRemote(
    private val firestore: FirebaseFirestore,
    private val accounts: SyncAccounts,
) : SyncRemote {

    override suspend fun push(batch: SyncBatch) {
        guarded {
            val user = userDocument()
            batch.days.forEach { day -> pushDay(user.collection(DAYS).document(day.date.toString()), day) }
            batch.settings?.let { pushSettings(user.collection(SETTINGS).document(SETTINGS_DOCUMENT), it) }
        }
    }

    // Read from the server only: offline, the default source answers from its cache, and the sync would seem to succeed.
    override suspend fun pull(cursor: Long): PullResult = guarded {
        val user = userDocument()
        val start = overlapStart(cursor)
        var newCursor = cursor

        val changedDays = user.collection(DAYS)
            .whereGreaterThan(SERVER_UPDATED_AT_FIELD, cursorTimestamp(start))
            .get(Source.SERVER)
            .await()
            .documents
            .map { document ->
                newCursor = maxOf(newCursor, serverCursorOf(document.data))
                SyncDocumentCodec.decodeDay(LocalDate.parse(document.id), document.data.orEmpty())
            }

        val settingsData = user.collection(SETTINGS).document(SETTINGS_DOCUMENT).get(Source.SERVER).await().data
        val changedSettings = settingsData?.let { data ->
            val updated = serverCursorOf(data)
            if (updated > start) {
                newCursor = maxOf(newCursor, updated)
                SyncDocumentCodec.decodeSettings(data)
            } else {
                null
            }
        }

        PullResult(SyncBatch(days = changedDays, settings = changedSettings), newCursor)
    }

    override suspend fun deleteAll() {
        guarded {
            val user = userDocument()
            user.collection(DAYS).get().await().documents.chunked(BATCH_LIMIT).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            user.collection(SETTINGS).document(SETTINGS_DOCUMENT).delete().await()
        }
    }

    private suspend fun pushDay(reference: DocumentReference, day: SyncedDay) {
        firestore.runTransaction { transaction ->
            val remote = transaction.get(reference).data?.let { SyncDocumentCodec.decodeDay(day.date, it) }
            val merged = SyncMerge.day(local = remote, remote = day)
            transaction.set(reference, withServerTime(SyncDocumentCodec.encodeDay(merged)))
        }.await()
    }

    private suspend fun pushSettings(reference: DocumentReference, settings: SyncedSettings) {
        firestore.runTransaction { transaction ->
            val remote = transaction.get(reference).data?.let(SyncDocumentCodec::decodeSettings)
            val merged = SyncMerge.settings(local = remote, remote = settings)
            if (merged != null) {
                transaction.set(reference, withServerTime(SyncDocumentCodec.encodeSettings(merged)))
            }
        }.await()
    }

    private fun userDocument() = firestore.collection(USERS).document(accountId())

    private fun accountId(): String = accounts.currentAccount()?.id ?: throw SyncException.NotSignedIn()

    // Turns a failure of the remote into a SyncException; sync exceptions pass through unchanged.
    private suspend fun <T> guarded(block: suspend () -> T): T = try {
        block()
    } catch (exception: FirebaseFirestoreException) {
        throw syncExceptionOf(exception.code.value(), exception)
    } catch (exception: FirebaseNetworkException) {
        throw SyncException.Offline(exception)
    } catch (exception: FirebaseException) {
        throw SyncException.Unavailable(exception)
    } catch (exception: IllegalArgumentException) {
        throw SyncException.Unavailable(exception)
    }

    private companion object {
        const val USERS = "users"
        const val DAYS = "days"
        const val SETTINGS = "settings"
        const val SETTINGS_DOCUMENT = "preferences"

        /** Firestore accepts at most 500 writes per batch. */
        const val BATCH_LIMIT = 500
    }
}

private fun withServerTime(document: Map<String, Any>): Map<String, Any> =
    document + (SERVER_UPDATED_AT_FIELD to FieldValue.serverTimestamp())

private fun serverCursorOf(data: Map<String, Any?>?): Long {
    val timestamp = data?.get(SERVER_UPDATED_AT_FIELD) as? Timestamp ?: return 0
    return SyncDocumentCodec.cursorOf(timestamp.seconds, timestamp.nanoseconds)
}

private fun cursorTimestamp(cursor: Long) = Timestamp(
    SyncDocumentCodec.cursorSeconds(cursor),
    SyncDocumentCodec.cursorNanoseconds(cursor),
)
