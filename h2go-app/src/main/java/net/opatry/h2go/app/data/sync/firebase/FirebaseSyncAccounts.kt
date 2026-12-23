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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import net.opatry.h2go.sync.domain.SyncAccount
import net.opatry.h2go.sync.domain.SyncAccounts
import net.opatry.h2go.sync.domain.SyncException

/** The Firebase Authentication account, signed in with a Google ID token. */
internal class FirebaseSyncAccounts(private val auth: FirebaseAuth) : SyncAccounts {

    override fun observeAccount(): Flow<SyncAccount?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toSyncAccount()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override fun currentAccount(): SyncAccount? = auth.currentUser?.toSyncAccount()

    override suspend fun signIn(googleIdToken: String) {
        try {
            auth.signInWithCredential(GoogleAuthProvider.getCredential(googleIdToken, null)).await()
        } catch (exception: FirebaseException) {
            throw SyncException.Unavailable(exception)
        }
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun deleteAccount() {
        val user = auth.currentUser ?: throw SyncException.NotSignedIn()
        try {
            user.delete().await()
        } catch (exception: FirebaseException) {
            // Typically a sign-in too old: the user must sign in again before the account can be deleted.
            throw SyncException.Unavailable(exception)
        }
    }

    private fun com.google.firebase.auth.FirebaseUser.toSyncAccount() = SyncAccount(id = uid, email = email)
}
