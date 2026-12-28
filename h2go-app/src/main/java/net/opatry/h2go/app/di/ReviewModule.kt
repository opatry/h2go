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

package net.opatry.h2go.app.di

import com.google.android.play.core.review.ReviewManager
import com.google.android.play.core.review.ReviewManagerFactory
import net.opatry.h2go.app.platform.PlayReviews
import net.opatry.h2go.app.review.data.RoomReviewRequests
import net.opatry.h2go.app.review.domain.IsReviewDueUseCase
import net.opatry.h2go.app.review.domain.ObserveReviewMomentsUseCase
import net.opatry.h2go.app.review.domain.RecordReviewRequestUseCase
import net.opatry.h2go.app.review.domain.ReviewRequests
import net.opatry.h2go.app.review.domain.StoreReviews
import net.opatry.h2go.app.review.presentation.ReviewViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val reviewModule = module {
    single<ReviewManager> { ReviewManagerFactory.create(androidContext()) }
    single { PlayReviews(get(), get()) } bind StoreReviews::class
    single<ReviewRequests> { RoomReviewRequests(get()) }
    factory { ObserveReviewMomentsUseCase(get(), get()) }
    factory { IsReviewDueUseCase(get(), get()) }
    factory { RecordReviewRequestUseCase(get()) }
    viewModelOf(::ReviewViewModel)
}
