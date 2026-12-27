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

package net.opatry.h2go.app.di

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import net.opatry.h2go.app.data.di.databaseModule
import net.opatry.h2go.onboarding.di.onboardingModule
import net.opatry.h2go.preference.di.preferencesModule
import net.opatry.h2go.settings.di.settingsModule
import net.opatry.h2go.tracking.di.trackingModule
import org.junit.jupiter.api.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

@OptIn(KoinExperimentalAPI::class)
class H2GoDITest {

    @Test
    fun `verify all modules`() {
        val allModules = module {
            includes(
                databaseModule,
                preferencesModule,
                onboardingModule,
                trackingModule,
                settingsModule,
                appModule,
                appUpdateModule,
                reviewModule,
            )
        }
        // The Firebase services come from firebaseModule, which the app adds at startup: they are checked on their own
        allModules.verify(
            extraTypes = listOf(
                Context::class,
                CoroutineScope::class,
                FirebaseAuth::class,
                FirebaseFirestore::class,
                // SyncTrigger takes the pending count as a flow, read from the local store when it is created
                Flow::class,
            ),
        )
    }
}
