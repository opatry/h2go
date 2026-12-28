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

package net.opatry.h2go.tracking.di

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import net.opatry.h2go.diagnostics.AnalyticsMarks
import net.opatry.h2go.tracking.data.DailyRecordMapper
import net.opatry.h2go.tracking.data.DailyRecordRepositoryImpl
import net.opatry.h2go.tracking.data.RoomAnalyticsMarks
import net.opatry.h2go.tracking.data.RoomReminderLog
import net.opatry.h2go.tracking.domain.AddGlassUseCase
import net.opatry.h2go.tracking.domain.ApplyPreferencesUseCase
import net.opatry.h2go.tracking.domain.DailyRecordRepository
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.ObserveDayUseCase
import net.opatry.h2go.tracking.domain.ObserveDrinkingAdviceUseCase
import net.opatry.h2go.tracking.domain.ObserveHistoryUseCase
import net.opatry.h2go.tracking.domain.ObserveReminderStateUseCase
import net.opatry.h2go.tracking.domain.ObserveTodayProgressUseCase
import net.opatry.h2go.tracking.domain.ReminderLog
import net.opatry.h2go.tracking.domain.RemoveGlassUseCase
import net.opatry.h2go.tracking.domain.SendDaySummaryUseCase
import net.opatry.h2go.tracking.domain.SendGlassAnalyticsUseCase
import net.opatry.h2go.tracking.domain.SendOncePerDayUseCase
import net.opatry.h2go.tracking.domain.SuggestWidgetUseCase
import net.opatry.h2go.tracking.domain.TimeZoneProvider
import net.opatry.h2go.tracking.presentation.HistoryViewModel
import net.opatry.h2go.tracking.presentation.TodayViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.time.Clock

val trackingModule = module {
    singleOf(::DailyRecordMapper)

    single<Clock> { Clock.System }

    single<DailyRecordRepository> { DailyRecordRepositoryImpl(dao = get(), mapper = get(), clock = get()) }
    single<ReminderLog> { RoomReminderLog(dao = get()) }
    single<AnalyticsMarks> { RoomAnalyticsMarks(dao = get()) }
    single { TimeZoneProvider(TimeZone::currentSystemDefault) }

    singleOf(::ObserveCurrentDateUseCase)
    singleOf(::ObserveDayUseCase)
    singleOf(::AddGlassUseCase)
    singleOf(::RemoveGlassUseCase)
    singleOf(::ApplyPreferencesUseCase)
    single<DayOfWeek> {
        val firstDay = WeekFields.of(Locale.getDefault()).firstDayOfWeek
        DayOfWeek.entries.first { it.isoDayNumber == firstDay.value }
    }
    singleOf(::ObserveHistoryUseCase)
    singleOf(::ObserveTodayProgressUseCase)
    singleOf(::ObserveReminderStateUseCase)
    singleOf(::ObserveDrinkingAdviceUseCase)
    singleOf(::SuggestWidgetUseCase)
    singleOf(::SendOncePerDayUseCase)
    singleOf(::SendDaySummaryUseCase)
    singleOf(::SendGlassAnalyticsUseCase)

    viewModelOf(::TodayViewModel)
    viewModelOf(::HistoryViewModel)
}
