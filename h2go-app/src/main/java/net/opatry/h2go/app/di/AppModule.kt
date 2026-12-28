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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import net.opatry.h2go.R
import net.opatry.h2go.app.analytics.domain.ReportUserPropertiesUseCase
import net.opatry.h2go.app.analytics.presentation.UserPropertiesViewModel
import net.opatry.h2go.app.data.credits.AboutLibrariesParser
import net.opatry.h2go.app.data.credits.ResourceLibrariesRepository
import net.opatry.h2go.app.data.sync.RoomSyncLocalStore
import net.opatry.h2go.app.data.sync.SyncMapping
import net.opatry.h2go.app.data.sync.firebase.FirebaseSyncAccounts
import net.opatry.h2go.app.data.sync.firebase.FirestoreSyncRemote
import net.opatry.h2go.app.diagnostics.buildAnalytics
import net.opatry.h2go.app.diagnostics.buildAppLogger
import net.opatry.h2go.app.platform.AndroidHomeScreenWidget
import net.opatry.h2go.app.platform.AndroidNotificationPermission
import net.opatry.h2go.app.platform.GoogleIdTokenProvider
import net.opatry.h2go.app.presentation.AppViewModel
import net.opatry.h2go.app.reminders.ReminderNotifier
import net.opatry.h2go.app.reminders.ReminderScheduler
import net.opatry.h2go.app.reminders.ReminderSync
import net.opatry.h2go.app.sync.presentation.RestoreRecapViewModel
import net.opatry.h2go.app.sync.presentation.SyncSettingsViewModel
import net.opatry.h2go.app.sync.presentation.SyncSignInViewModel
import net.opatry.h2go.app.sync.work.ForegroundSync
import net.opatry.h2go.app.sync.work.SyncRequester
import net.opatry.h2go.app.sync.work.SyncScheduler
import net.opatry.h2go.app.sync.work.SyncTrigger
import net.opatry.h2go.app.widget.WidgetDayScheduler
import net.opatry.h2go.app.widget.WidgetSync
import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.preference.domain.NotificationPermission
import net.opatry.h2go.settings.domain.LibrariesRepository
import net.opatry.h2go.sync.domain.ConnectSyncUseCase
import net.opatry.h2go.sync.domain.DeleteSyncedDataUseCase
import net.opatry.h2go.sync.domain.DismissRestoreRecapUseCase
import net.opatry.h2go.sync.domain.IsSyncDueUseCase
import net.opatry.h2go.sync.domain.ObserveRestoreRecapUseCase
import net.opatry.h2go.sync.domain.ObserveSyncStatusUseCase
import net.opatry.h2go.sync.domain.SignInToSyncUseCase
import net.opatry.h2go.sync.domain.SignOutOfSyncUseCase
import net.opatry.h2go.sync.domain.SyncAccounts
import net.opatry.h2go.sync.domain.SyncLocalStore
import net.opatry.h2go.sync.domain.SyncNowUseCase
import net.opatry.h2go.sync.domain.SyncRemote
import net.opatry.h2go.tracking.domain.HomeScreenWidget
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    single<AppLogger> { buildAppLogger() }
    single<Analytics> { buildAnalytics(androidContext()) }
    factory { ReportUserPropertiesUseCase(get(), get(), get(), get()) }
    viewModelOf(::UserPropertiesViewModel)
    single<HomeScreenWidget> { AndroidHomeScreenWidget(androidContext()) }
    single<NotificationPermission> { AndroidNotificationPermission(androidContext()) }
    single<LibrariesRepository> { ResourceLibrariesRepository(androidContext(), AboutLibrariesParser()) }
    single { SyncMapping(get()) }
    single<SyncLocalStore> { RoomSyncLocalStore(get(), get(), get(), get()) }
    single<SyncAccounts> { FirebaseSyncAccounts(get()) }
    single<SyncRemote> { FirestoreSyncRemote(get(), get()) }
    single { GoogleIdTokenProvider(androidContext().getString(R.string.default_web_client_id)) }
    single<SyncRequester> { SyncScheduler(androidContext()) }
    single {
        SyncTrigger(
            pendingCount = get<SyncLocalStore>().observePendingCount(),
            accounts = get(),
            requester = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    }
    single {
        ForegroundSync(get(), get(), CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
    factory { IsSyncDueUseCase(get(), get(), get()) }
    factory { SyncNowUseCase(get(), get(), get(), get()) }
    factory { SignInToSyncUseCase(get(), get()) }
    factory { SignOutOfSyncUseCase(get()) }
    factory { DeleteSyncedDataUseCase(get(), get(), get()) }
    factory { ObserveSyncStatusUseCase(get(), get()) }
    factory { ConnectSyncUseCase(get(), get(), get()) }
    factory { ObserveRestoreRecapUseCase(get()) }
    factory { DismissRestoreRecapUseCase(get()) }
    viewModelOf(::SyncSettingsViewModel)
    viewModelOf(::SyncSignInViewModel)
    viewModelOf(::RestoreRecapViewModel)

    single { WidgetSync(androidContext(), get(), CoroutineScope(SupervisorJob() + Dispatchers.Default)) }
    single { WidgetDayScheduler(androidContext(), get(), get()) }
    single { ReminderScheduler(androidContext()) }
    single { ReminderNotifier(androidContext(), get()) }
    single {
        ReminderSync(get(), get(), get(), get(), get(), CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }

    viewModelOf(::AppViewModel)
}
