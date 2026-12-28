/*
 * Copyright (c) 2026 Olivier Patry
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

package net.opatry.h2go.app.platform

import android.app.Activity
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.ReviewManager
import kotlinx.coroutines.tasks.await
import net.opatry.h2go.app.review.domain.StoreReviews
import net.opatry.h2go.diagnostics.AppLogger

/** The in-app rating card of Google Play. The only user of the Play review API. */
class PlayReviews(
    private val manager: ReviewManager,
    private val logger: AppLogger,
) : StoreReviews {
    private var prepared: ReviewInfo? = null

    override suspend fun prepare() {
        prepared = manager.requestReviewFlow().await()
    }

    /** Shows the card got by the last [prepare]. Play may decide to show nothing, and does not tell. */
    fun show(activity: Activity) {
        val info = checkNotNull(prepared) { "The card is shown only once prepared" }
        prepared = null
        manager.launchReviewFlow(activity, info).addOnFailureListener { logger.nonFatal(it, "review.show") }
    }
}
